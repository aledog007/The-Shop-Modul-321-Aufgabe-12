package ch.theshop.cart;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cart endpoints. The gateway sets X-User-Id from the JWT, see docs/contracts.md. */
@RestController
@RequestMapping("/api/cart")
public class CartController {

  private final CartService cartService;

  CartController(CartService cartService) {
    this.cartService = cartService;
  }

  @GetMapping
  Cart get(@RequestHeader("X-User-Id") Long userId) {
    return cartService.getCart(userId);
  }

  @PostMapping("/items")
  Cart add(@RequestHeader("X-User-Id") Long userId, @RequestBody AddItemRequest request) {
    return cartService.addItem(userId, request.productId(), request.quantity());
  }

  @DeleteMapping("/items/{productId}")
  Cart remove(@RequestHeader("X-User-Id") Long userId, @PathVariable Long productId) {
    return cartService.removeItem(userId, productId);
  }
}
