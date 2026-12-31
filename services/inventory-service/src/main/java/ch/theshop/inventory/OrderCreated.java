package ch.theshop.inventory;

import java.util.List;

/** Kafka message from the order-service, see docs/contracts.md. */
public record OrderCreated(Long orderId, Long userId, List<Item> items) {

  /** Ordered product. */
  public record Item(Long productId, int quantity) {}
}
