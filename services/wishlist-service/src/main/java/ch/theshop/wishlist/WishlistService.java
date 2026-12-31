package ch.theshop.wishlist;

import java.util.List;
import org.springframework.stereotype.Service;

/** Saves, shows and removes products on the wishlist. */
@Service
public class WishlistService {

  private final WishlistItemRepository wishlistItemRepository;

  WishlistService(WishlistItemRepository wishlistItemRepository) {
    this.wishlistItemRepository = wishlistItemRepository;
  }

  public List<WishlistItem> getWishlist(Long userId) {
    return wishlistItemRepository.findByUserId(userId);
  }

  /** Every product can only be on the wishlist once. */
  public void addItem(Long userId, Long productId) {
    // save() would silently overwrite an existing item, so check first
    if (wishlistItemRepository.findByUserIdAndProductId(userId, productId).isPresent()) {
      throw new AlreadyOnWishlistException();
    }
    wishlistItemRepository.save(new WishlistItem(userId, productId));
  }

  /** Searches by user and product, so nobody can remove items of someone else. */
  public void removeItem(Long userId, Long productId) {
    WishlistItem item =
        wishlistItemRepository
            .findByUserIdAndProductId(userId, productId)
            .orElseThrow(NotOnWishlistException::new);
    wishlistItemRepository.delete(item);
  }
}
