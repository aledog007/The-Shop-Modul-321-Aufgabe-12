package ch.theshop.cart;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The cart must not contain more of a product than the inventory-service has in stock. */
public class NotEnoughStockException extends ResponseStatusException {

  public NotEnoughStockException() {
    super(HttpStatus.CONFLICT, "Not enough stock");
  }
}
