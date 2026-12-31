package ch.theshop.order;

/** Kafka message from the inventory-service, see docs/contracts.md. */
public record StockRejected(Long orderId, Long userId, String reason) {}
