package ch.theshop.order;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

/** Ordered product with the name and price it had in the cart. */
@Embeddable
public class OrderItem {

  private Long productId;
  private String name;
  private BigDecimal unitPrice;
  private int quantity;

  protected OrderItem() {} // for JPA

  OrderItem(CartItem item) {
    this.productId = item.productId();
    this.name = item.name();
    this.unitPrice = item.unitPrice();
    this.quantity = item.quantity();
  }

  BigDecimal lineTotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity));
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
