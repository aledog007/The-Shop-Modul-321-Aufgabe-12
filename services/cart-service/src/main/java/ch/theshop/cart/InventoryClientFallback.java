package ch.theshop.cart;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Used when the inventory-service fails: without price and stock nothing is added, so 503. */
@Component
class InventoryClientFallback implements InventoryClient {

  @Override
  public Optional<Product> getProduct(Long id) {
    throw new ResponseStatusException(
        HttpStatus.SERVICE_UNAVAILABLE, "Inventory service is not available");
  }
}
