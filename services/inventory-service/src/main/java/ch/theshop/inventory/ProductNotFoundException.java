package ch.theshop.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** There is no product with the requested id. */
public class ProductNotFoundException extends ResponseStatusException {

  public ProductNotFoundException() {
    super(HttpStatus.NOT_FOUND, "Product not found");
  }
}
