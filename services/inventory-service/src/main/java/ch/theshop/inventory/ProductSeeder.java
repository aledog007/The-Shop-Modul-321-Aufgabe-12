package ch.theshop.inventory;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Adds a few test products on the first startup. */
@Component
public class ProductSeeder {

  private final ProductRepository productRepository;

  ProductSeeder(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  /** Does nothing if there are already products, so a restart does not add them twice. */
  @EventListener(ApplicationReadyEvent.class)
  public void seedIfEmpty() {
    if (productRepository.count() > 0) {
      return;
    }
    productRepository.saveAll(
        List.of(
            new Product("Tasse", "Weisse Kaffeetasse", new BigDecimal("19.90"), 10),
            new Product("Teller", "Flacher Teller aus Keramik", new BigDecimal("12.50"), 20),
            new Product("Wasserflasche", "Trinkflasche, 0.75 Liter", new BigDecimal("24.00"), 5)));
  }
}
