package ch.theshop.wishlist;

import java.util.List;

/** Saves, shows and removes products on the wishlist. Not implemented yet. */
public class WishlistService {

  WishlistService(WishlistItemRepository wishlistItemRepository) {}

  public List<WishlistItem> getWishlist(Long userId) {
    return List.of();
  }

  public void addItem(Long userId, Long productId) {}

  public void removeItem(Long userId, Long productId) {}
}
