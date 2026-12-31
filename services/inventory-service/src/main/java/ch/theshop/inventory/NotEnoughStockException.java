package ch.theshop.inventory;

/** At least one product of the order is not available, so nothing is reserved. */
public class NotEnoughStockException extends RuntimeException {

  public NotEnoughStockException(Long productId) {
    super("not enough stock for product " + productId);
  }
}
