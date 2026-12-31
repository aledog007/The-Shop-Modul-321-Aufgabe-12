package ch.theshop.order;

import java.util.ArrayList;
import java.util.List;

/** Kafka message to the inventory-service, see docs/contracts.md. */
public record OrderCreated(Long orderId, Long userId, List<Item> items) {

  /** The inventory-service only needs to know what and how many, not the price. */
  public record Item(Long productId, int quantity) {}

  static OrderCreated from(Order order) {
    List<Item> items = new ArrayList<>();
    for (OrderItem item : order.getItems()) {
      items.add(new Item(item.getProductId(), item.getQuantity()));
    }
    return new OrderCreated(order.getId(), order.getUserId(), items);
  }
}
