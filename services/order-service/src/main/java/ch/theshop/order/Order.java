package ch.theshop.order;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Order of a user. Starts as PENDING. */
@Entity
@Table(name = "orders") // ORDER is a reserved word in SQL
public class Order {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long userId;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  @ElementCollection
  @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
  private List<OrderItem> items;

  private BigDecimal total;
  private Instant createdAt;

  protected Order() {} // for JPA

  Order(Long userId, List<OrderItem> items) {
    this.userId = userId;
    this.status = OrderStatus.PENDING;
    this.items = items;
    this.createdAt = Instant.now();

    BigDecimal sum = BigDecimal.ZERO;
    for (OrderItem item : items) {
      sum = sum.add(item.lineTotal());
    }
    this.total = sum;
  }

  void confirm() {
    changeStatus(OrderStatus.CONFIRMED);
  }

  void reject() {
    changeStatus(OrderStatus.REJECTED);
  }

  private void changeStatus(OrderStatus newStatus) {
    if (status != OrderStatus.PENDING) {
      throw new IllegalStateException(
          "Order " + id + " is already " + status + " and cannot become " + newStatus);
    }
    status = newStatus;
  }

  public Long getId() {
    return id;
  }

  @JsonIgnore
  public Long getUserId() {
    return userId;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public List<OrderItem> getItems() {
    return items;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
