package ch.theshop.cart;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Only products that are in the cart can be removed. */
public class ItemNotInCartException extends ResponseStatusException {

  public ItemNotInCartException() {
    super(HttpStatus.NOT_FOUND, "Product is not in the cart");
  }
}
