package ch.theshop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Product endpoints with a real database, see docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class ProductControllerTest {

  private static final long UNKNOWN_ID = 999_999L;

  @Autowired private MockMvc mockMvc;
  @Autowired private ProductRepository productRepository;

  // tests must not influence each other, also removes the products seeded on startup
  @BeforeEach
  void cleanUp() {
    productRepository.deleteAll();
  }

  @Test
  void listsAllProducts() throws Exception {
    saveProduct("Tasse", 3);
    saveProduct("Teller", 0);

    mockMvc
        .perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[*].name", containsInAnyOrder("Tasse", "Teller")));
  }

  @Test
  void showsOneProductWithAllFields() throws Exception {
    Product cup = saveProduct("Tasse", 3);

    mockMvc
        .perform(get("/api/products/" + cup.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(cup.getId()))
        .andExpect(jsonPath("$.name").value("Tasse"))
        .andExpect(jsonPath("$.description").value("Beschreibung von Tasse"))
        .andExpect(jsonPath("$.price").value(19.90))
        .andExpect(jsonPath("$.stock").value(3));
  }

  @Test
  void unknownProductIsNotFound() throws Exception {
    mockMvc
        .perform(get("/api/products/" + UNKNOWN_ID))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product not found"));
  }

  @Test
  void restockIncreasesStockAndReturnsProduct() throws Exception {
    Product cup = saveProduct("Tasse", 3);

    restock(cup.getId(), "{\"quantity\": 5}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(cup.getId()))
        .andExpect(jsonPath("$.stock").value(8));

    assertThat(stockInDatabase(cup)).isEqualTo(8);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -3})
  void restockWithQuantityOfZeroOrLessIsBadRequest(int quantity) throws Exception {
    Product cup = saveProduct("Tasse", 3);

    restock(cup.getId(), "{\"quantity\": " + quantity + "}").andExpect(status().isBadRequest());

    assertThat(stockInDatabase(cup)).isEqualTo(3);
  }

  @Test
  void restockWithoutQuantityIsBadRequest() throws Exception {
    Product cup = saveProduct("Tasse", 3);

    restock(cup.getId(), "{}").andExpect(status().isBadRequest());

    assertThat(stockInDatabase(cup)).isEqualTo(3);
  }

  @Test
  void restockOfUnknownProductIsNotFound() throws Exception {
    restock(UNKNOWN_ID, "{\"quantity\": 5}").andExpect(status().isNotFound());
  }

  private ResultActions restock(long productId, String body) throws Exception {
    return mockMvc.perform(
        put("/api/products/" + productId + "/stock")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private Product saveProduct(String name, int stock) {
    return productRepository.save(
        new Product(name, "Beschreibung von " + name, new BigDecimal("19.90"), stock));
  }

  private int stockInDatabase(Product product) {
    return productRepository.findById(product.getId()).orElseThrow().getStock();
  }
}
