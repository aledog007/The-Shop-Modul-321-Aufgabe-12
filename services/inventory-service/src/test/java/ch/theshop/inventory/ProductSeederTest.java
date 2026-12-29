package ch.theshop.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Test products on startup, so the shop is not empty after docker compose up. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
class ProductSeederTest {

  @Autowired private ProductSeeder productSeeder;
  @Autowired private ProductRepository productRepository;

  @BeforeEach
  void cleanUp() {
    productRepository.deleteAll();
  }

  @Test
  void seedsProductsThatCanBeOrdered() {
    productSeeder.seedIfEmpty();

    assertThat(productRepository.findAll())
        .hasSizeGreaterThanOrEqualTo(3)
        .allSatisfy(
            product -> {
              assertThat(product.getName()).isNotBlank();
              assertThat(product.getPrice()).isPositive();
              assertThat(product.getStock()).isPositive();
            });
  }

  // the data stays in a docker volume, a restart must not add the products a second time
  @Test
  void doesNotSeedWhenProductsAlreadyExist() {
    productRepository.save(new Product("Tasse", "Weisse Kaffeetasse", new BigDecimal("19.90"), 3));

    productSeeder.seedIfEmpty();

    assertThat(productRepository.count()).isEqualTo(1);
  }
}
