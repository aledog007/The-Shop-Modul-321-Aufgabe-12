package ch.theshop.cart;

import java.util.Optional;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Reads products from the inventory-service. */
@FeignClient(
    name = "inventory-service",
    dismiss404 = true, // 404 becomes an empty Optional
    fallback = InventoryClientFallback.class)
public interface InventoryClient {

  @GetMapping("/api/products/{id}")
  Optional<Product> getProduct(@PathVariable Long id);
}
