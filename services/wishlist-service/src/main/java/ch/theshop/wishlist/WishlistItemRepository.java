package ch.theshop.wishlist;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for wishlist items. */
public interface WishlistItemRepository extends JpaRepository<WishlistItem, WishlistItemId> {

  List<WishlistItem> findByUserId(Long userId);

  Optional<WishlistItem> findByUserIdAndProductId(Long userId, Long productId);
}
