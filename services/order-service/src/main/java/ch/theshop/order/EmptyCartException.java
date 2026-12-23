package ch.theshop.order;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** An order needs at least one item in the cart. */
public class EmptyCartException extends ResponseStatusException {

  public EmptyCartException() {
    super(HttpStatus.BAD_REQUEST, "Cart is empty");
  }
}
