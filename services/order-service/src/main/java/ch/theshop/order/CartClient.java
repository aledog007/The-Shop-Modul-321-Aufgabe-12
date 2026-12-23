package ch.theshop.order;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

/** Reads the cart of a user from the cart-service. */
@FeignClient(name = "cart-service", fallback = CartClientFallback.class)
public interface CartClient {

  @GetMapping("/api/cart")
  Cart getCart(@RequestHeader("X-User-Id") Long userId);
}
