package ch.theshop.wishlist;

import java.io.Serializable;

/** Primary key of a wishlist item: every product is at most once on the wishlist of a user. */
public record WishlistItemId(Long userId, Long productId) implements Serializable {}
