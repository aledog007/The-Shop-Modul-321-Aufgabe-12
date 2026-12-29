package ch.theshop.cart;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The inventory-service does not know the product. */
public class ProductNotFoundException extends ResponseStatusException {

  public ProductNotFoundException() {
    super(HttpStatus.NOT_FOUND, "Product not found");
  }
}
