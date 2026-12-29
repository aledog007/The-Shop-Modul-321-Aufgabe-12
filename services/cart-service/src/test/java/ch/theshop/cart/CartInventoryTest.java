package ch.theshop.cart;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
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

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Adding to the cart when there is not enough stock or the inventory-service has problems. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class CartInventoryTest {

  @RegisterExtension
  static final WireMockExtension inventoryService =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @Autowired private MockMvc mockMvc;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private CircuitBreakerRegistry circuitBreakers;

  // tells the app where the simulated inventory-service runs
  @DynamicPropertySource
  static void useSimulatedInventoryService(DynamicPropertyRegistry registry) {
    registry.add(
        "spring.cloud.discovery.client.simple.instances.inventory-service[0].uri",
        inventoryService::baseUrl);
  }

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    cartItemRepository.deleteAll();
    circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
  }

  @Test
  void moreThanTheStockIsConflictAndDoesNotChangeTheCart() throws Exception {
    inventoryAnswers(cupWithStock(5));
    addCups(3).andExpect(status().isOk());

    addCups(3)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Not enough stock"));

    assertThat(cartItemRepository.findByUserIdAndProductId(42L, 1L).orElseThrow().getQuantity())
        .isEqualTo(3);
  }

  @Test
  void unreachableInventoryIsServiceUnavailableButTheCartStillWorks() throws Exception {
    Product plate = new Product(2L, "Teller", new BigDecimal("5.00"), 10);
    cartItemRepository.save(new CartItem(42L, plate, 1));
    inventoryAnswers(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER));

    addCups(1)
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.detail").value("Inventory service is not available"));

    // nothing was added, and showing the cart does not need the inventory-service
    mockMvc
        .perform(MockMvcRequestBuilders.get("/api/cart").header("X-User-Id", 42))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].name").value("Teller"));
  }

  @Test
  void slowInventoryIsServiceUnavailable() throws Exception {
    // the time limit is 3 seconds, see application.properties
    inventoryAnswers(cupWithStock(5).withFixedDelay(5000));

    addCups(1).andExpect(status().isServiceUnavailable());

    assertThat(cartItemRepository.count()).isZero();
  }

  @Test
  void stopsCallingTheInventoryAfterTenFailures() throws Exception {
    inventoryAnswers(serverError());

    for (int i = 0; i < 12; i++) {
      addCups(1).andExpect(status().isServiceUnavailable());
    }

    inventoryService.verify(10, getRequestedFor(urlEqualTo("/api/products/1")));
  }

  private void inventoryAnswers(ResponseDefinitionBuilder answer) {
    inventoryService.stubFor(get("/api/products/1").willReturn(answer));
  }

  private static ResponseDefinitionBuilder cupWithStock(int stock) {
    return okJson(
        """
        {"id": 1, "name": "Tasse", "description": "Weisse Kaffeetasse",
          "price": 19.90, "stock": %d}
        """
            .formatted(stock));
  }

  private ResultActions addCups(int quantity) throws Exception {
    return mockMvc.perform(
        post("/api/cart/items")
            .header("X-User-Id", 42)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"productId\": 1, \"quantity\": " + quantity + "}"));
  }
}
