package ch.theshop.cart;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** Product in the cart of a user, with the name and price it had when it was added. */
@Entity
@Table(name = "cart_items")
@IdClass(CartItemId.class)
public class CartItem {

  @Id private Long userId;
  @Id private Long productId;
  private String name;
  private BigDecimal unitPrice;
  private int quantity;

  protected CartItem() {} // for JPA

  CartItem(Long userId, Product product, int quantity) {
    this.userId = userId;
    this.productId = product.id();
    this.name = product.name();
    this.unitPrice = product.price();
    this.quantity = quantity;
  }

  void addQuantity(int quantity) {
    this.quantity += quantity;
  }

  public BigDecimal getLineTotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity));
  }

  @JsonIgnore
  public Long getUserId() {
    return userId;
  }

  public Long getProductId() {
    return productId;
  }

  public String getName() {
    return name;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public int getQuantity() {
    return quantity;
  }
}
