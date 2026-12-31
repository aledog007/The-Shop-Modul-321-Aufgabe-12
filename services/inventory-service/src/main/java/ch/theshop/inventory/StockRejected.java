package ch.theshop.inventory;

/** Kafka message to the order-service, see docs/contracts.md. */
public record StockRejected(Long orderId, Long userId, String reason) {}
