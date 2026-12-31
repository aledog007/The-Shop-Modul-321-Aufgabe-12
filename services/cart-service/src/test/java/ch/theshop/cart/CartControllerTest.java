package ch.theshop.cart;

import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Cart endpoints with a real database, only the inventory-service is simulated. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class CartControllerTest {

  @RegisterExtension
  static final WireMockExtension inventoryService =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @Autowired private MockMvc mockMvc;
  @Autowired private CartItemRepository cartItemRepository;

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
  }

  @Test
  void newUserHasAnEmptyCart() throws Exception {
    getCartOfUser42()
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json("{\"userId\": 42, \"items\": [], \"total\": 0}", JsonCompareMode.STRICT));
  }

  // STRICT: a missing, renamed or additional field fails, because the order-service reads this JSON
  @Test
  void addingReturnsTheCartAsDefinedInTheContract() throws Exception {
    inventoryHasCupFor("19.90");

    addToCart("{\"productId\": 1, \"quantity\": 2}")
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"userId": 42, "total": 39.80, "items": [{"productId": 1, "name": "Tasse",
                      "unitPrice": 19.90, "quantity": 2, "lineTotal": 39.80}]}
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void sameProductAgainIsOneLineWithTheFirstPrice() throws Exception {
    inventoryHasCupFor("19.90");
    addToCart("{\"productId\": 1, \"quantity\": 2}");
    inventoryHasCupFor("25.00");
    addToCart("{\"productId\": 1, \"quantity\": 3}");

    getCartOfUser42()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].quantity").value(5))
        .andExpect(jsonPath("$.items[0].unitPrice").value(19.90))
        .andExpect(jsonPath("$.total").value(99.50));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -3})
  void quantityOfZeroOrLessIsBadRequest(int quantity) throws Exception {
    inventoryHasCupFor("19.90");

    addToCart("{\"productId\": 1, \"quantity\": " + quantity + "}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Quantity must be greater than 0"));

    assertThat(cartItemRepository.count()).isZero();
  }

  @Test
  void missingProductIdIsBadRequest() throws Exception {
    addToCart("{\"quantity\": 2}").andExpect(status().isBadRequest());
  }

  @Test
  void unknownProductIsNotFound() throws Exception {
    inventoryService.stubFor(WireMock.get("/api/products/99").willReturn(notFound()));

    addToCart("{\"productId\": 99, \"quantity\": 1}")
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product not found"));

    assertThat(cartItemRepository.count()).isZero();
  }

  @Test
  void removingReturnsTheRemainingCart() throws Exception {
    saveItem(42L, 1L);
    saveItem(42L, 2L);

    removeFromCart(1)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].productId").value(2))
        .andExpect(jsonPath("$.total").value(5.00));
  }

  @Test
  void removingProductThatIsNotInTheCartIsNotFound() throws Exception {
    removeFromCart(1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product is not in the cart"));
  }

  @Test
  void cartOfSomeoneElseIsNotShown() throws Exception {
    saveItem(99L, 1L);

    getCartOfUser42().andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(0)));
  }

  @Test
  void productInTheCartOfSomeoneElseCannotBeRemoved() throws Exception {
    saveItem(99L, 1L);

    removeFromCart(1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product is not in the cart"));

    assertThat(cartItemRepository.findByUserId(99L)).hasSize(1);
  }

  private void inventoryHasCupFor(String price) {
    inventoryService.stubFor(
        WireMock.get("/api/products/1")
            .willReturn(
                okJson(
                    """
                    {"id": 1, "name": "Tasse", "description": "Weisse Kaffeetasse",
                      "price": %s, "stock": 10}
                    """
                        .formatted(price))));
  }

  private ResultActions getCartOfUser42() throws Exception {
    return mockMvc.perform(get("/api/cart").header("X-User-Id", 42));
  }

  private ResultActions addToCart(String body) throws Exception {
    return mockMvc.perform(
        post("/api/cart/items")
            .header("X-User-Id", 42)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private ResultActions removeFromCart(long productId) throws Exception {
    return mockMvc.perform(delete("/api/cart/items/" + productId).header("X-User-Id", 42));
  }

  private void saveItem(Long userId, Long productId) {
    Product product = new Product(productId, "Teller", new BigDecimal("5.00"), 10);
    cartItemRepository.save(new CartItem(userId, product, 1));
  }
}
