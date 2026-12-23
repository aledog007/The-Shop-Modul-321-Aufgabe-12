package ch.theshop.order;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Order endpoints with a real database, only the cart-service is simulated. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class OrderControllerTest {

  @RegisterExtension
  static final WireMockExtension cartService =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @Autowired private MockMvc mockMvc;
  @Autowired private OrderRepository orderRepository;
  @Autowired private CircuitBreakerRegistry circuitBreakers;

  // tells the app where the simulated cart-service runs
  @DynamicPropertySource
  static void useSimulatedCartService(DynamicPropertyRegistry registry) {
    registry.add(
        "spring.cloud.discovery.client.simple.instances.cart-service[0].uri", cartService::baseUrl);
  }

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    orderRepository.deleteAll();
    circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
  }

  @Test
  void createsOrderFromTheCartOfTheUser() throws Exception {
    cartService.stubFor(
        get("/api/cart")
            .withHeader("X-User-Id", equalTo("42"))
            .willReturn(
                okJson(
                    """
                    {"userId": 42, "total": 39.80, "items": [{"productId": 1, "name": "Tasse",
                      "unitPrice": 19.90, "quantity": 2, "lineTotal": 39.80}]}
                    """)));

    postOrder()
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.total").value(39.80))
        .andExpect(jsonPath("$.createdAt").isString())
        .andExpect(jsonPath("$.userId").doesNotExist())
        .andExpect(jsonPath("$.items[0].name").value("Tasse"));

    assertThat(orderRepository.findAll()).extracting(Order::getUserId).containsExactly(42L);
  }

  @Test
  void emptyCartIsBadRequest() throws Exception {
    cartService.stubFor(
        get("/api/cart").willReturn(okJson("{\"userId\": 42, \"items\": [], \"total\": 0}")));

    postOrder()
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Cart is empty"));

    assertThat(orderRepository.count()).isZero();
  }

  @Test
  void unreachableCartServiceIsServiceUnavailableAndSavesNothing() throws Exception {
    cartService.stubFor(
        get("/api/cart").willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    postOrder()
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.detail").value("Cart service is not available"));

    assertThat(orderRepository.count()).isZero();
  }

  @Test
  void slowCartServiceIsServiceUnavailable() throws Exception {
    // the time limit is 3 seconds, see application.properties
    cartService.stubFor(
        get("/api/cart")
            .willReturn(
                okJson("{\"userId\": 42, \"items\": [], \"total\": 0}").withFixedDelay(5000)));

    postOrder().andExpect(status().isServiceUnavailable());
  }

  @Test
  void stopsCallingTheCartServiceAfterTenFailures() throws Exception {
    cartService.stubFor(get("/api/cart").willReturn(serverError()));

    for (int i = 0; i < 12; i++) {
      postOrder().andExpect(status().isServiceUnavailable());
    }

    cartService.verify(10, getRequestedFor(urlEqualTo("/api/cart")));
  }

  @Test
  void listsOnlyOwnOrders() throws Exception {
    Order own = saveOrder(42L);
    saveOrder(99L);

    getAsUser42("/api/orders")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id").value(own.getId()));
  }

  @Test
  void showsOwnOrderWithItems() throws Exception {
    Order own = saveOrder(42L);

    getAsUser42("/api/orders/" + own.getId())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(5.00))
        .andExpect(jsonPath("$.items[0].name").value("Teller"));
  }

  @Test
  void orderOfSomeoneElseIsNotFound() throws Exception {
    Order foreign = saveOrder(99L);

    getAsUser42("/api/orders/" + foreign.getId()).andExpect(status().isNotFound());
  }

  private ResultActions postOrder() throws Exception {
    return mockMvc.perform(post("/api/orders").header("X-User-Id", 42));
  }

  private ResultActions getAsUser42(String path) throws Exception {
    return mockMvc.perform(MockMvcRequestBuilders.get(path).header("X-User-Id", 42));
  }

  private Order saveOrder(Long userId) {
    BigDecimal price = new BigDecimal("5.00");
    CartItem plate = new CartItem(2L, "Teller", price, 1, price);
    return orderRepository.save(new Order(userId, List.of(new OrderItem(plate))));
  }
}
