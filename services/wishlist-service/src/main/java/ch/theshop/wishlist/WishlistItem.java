package ch.theshop.wishlist;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;

/** Product on the wishlist of a user. */
@Entity
@Table(name = "wishlist_items")
@IdClass(WishlistItemId.class)
public class WishlistItem {

  @Id private Long userId;
  @Id private Long productId;
  private Instant addedAt;

  protected WishlistItem() {} // for JPA

  WishlistItem(Long userId, Long productId) {
    this.userId = userId;
    this.productId = productId;
    this.addedAt = Instant.now();
  }

  @JsonIgnore
  public Long getUserId() {
    return userId;
  }

  public Long getProductId() {
    return productId;
  }

  public Instant getAddedAt() {
    return addedAt;
  }
}
