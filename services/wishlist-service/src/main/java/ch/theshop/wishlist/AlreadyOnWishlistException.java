package ch.theshop.wishlist;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The same product can only be on the wishlist once. */
public class AlreadyOnWishlistException extends ResponseStatusException {

  public AlreadyOnWishlistException() {
    super(HttpStatus.CONFLICT, "Product is already on the wishlist");
  }
}
