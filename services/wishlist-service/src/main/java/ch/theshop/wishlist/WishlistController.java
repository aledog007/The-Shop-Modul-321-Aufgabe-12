package ch.theshop.wishlist;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Wishlist endpoints. The gateway sets X-User-Id from the JWT, see docs/contracts.md. */
@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

  private final WishlistService wishlistService;

  WishlistController(WishlistService wishlistService) {
    this.wishlistService = wishlistService;
  }

  @GetMapping
  List<WishlistItem> get(@RequestHeader("X-User-Id") Long userId) {
    return wishlistService.getWishlist(userId);
  }

  @PostMapping("/items")
  @ResponseStatus(HttpStatus.CREATED)
  void add(@RequestHeader("X-User-Id") Long userId, @RequestBody AddItemRequest request) {
    wishlistService.addItem(userId, request.productId());
  }

  @DeleteMapping("/items/{productId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void remove(@RequestHeader("X-User-Id") Long userId, @PathVariable Long productId) {
    wishlistService.removeItem(userId, productId);
  }
}
