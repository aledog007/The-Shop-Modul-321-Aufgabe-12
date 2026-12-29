package ch.theshop.cart;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Adding to the cart needs a quantity of at least 1. */
public class InvalidQuantityException extends ResponseStatusException {

  public InvalidQuantityException() {
    super(HttpStatus.BAD_REQUEST, "Quantity must be greater than 0");
  }
}
