package ch.theshop.wishlist;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Only products that are on the wishlist can be removed. */
public class NotOnWishlistException extends ResponseStatusException {

  public NotOnWishlistException() {
    super(HttpStatus.NOT_FOUND, "Product is not on the wishlist");
  }
}
