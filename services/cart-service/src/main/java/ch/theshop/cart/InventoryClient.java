package ch.theshop.cart;

import java.util.Optional;

/** Reads products from the inventory-service. */
public interface InventoryClient {

  Optional<Product> getProduct(Long id);
}
