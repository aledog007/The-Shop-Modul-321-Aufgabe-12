package ch.theshop.cart;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for cart items. */
public interface CartItemRepository extends JpaRepository<CartItem, CartItemId> {

  List<CartItem> findByUserId(Long userId);

  Optional<CartItem> findByUserIdAndProductId(Long userId, Long productId);
}
