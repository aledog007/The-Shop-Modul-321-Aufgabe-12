package ch.theshop.inventory;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** Product that was taken out of the stock for an order. */
@Entity
@Table(name = "reservations")
@IdClass(ReservationId.class)
public class Reservation {

  @Id private Long orderId;
  @Id private Long productId;
  private int quantity;

  protected Reservation() {} // for JPA

  Reservation(Long orderId, Long productId, int quantity) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
  }

  @JsonIgnore
  public Long getOrderId() {
    return orderId;
  }

  public Long getProductId() {
    return productId;
  }

  public int getQuantity() {
    return quantity;
  }
}
