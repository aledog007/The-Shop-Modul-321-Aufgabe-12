package ch.theshop.order;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Used when the cart-service fails: without a cart there is no order, so answer 503. */
@Component
class CartClientFallback implements CartClient {

  @Override
  public Cart getCart(Long userId) {
    throw new ResponseStatusException(
        HttpStatus.SERVICE_UNAVAILABLE, "Cart service is not available");
  }
}
