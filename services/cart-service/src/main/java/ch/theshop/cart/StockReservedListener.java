package ch.theshop.cart;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Clears the cart as soon as the ordered products are reserved. */
@Component
public class StockReservedListener {

  private final CartService cartService;

  StockReservedListener(CartService cartService) {
    this.cartService = cartService;
  }

  @KafkaListener(topics = "stock-reserved")
  void clearCart(StockReserved event) {
    cartService.clearCart(event.userId());
  }
}
