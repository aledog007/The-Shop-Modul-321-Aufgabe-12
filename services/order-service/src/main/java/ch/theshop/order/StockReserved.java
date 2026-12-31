package ch.theshop.order;

/** Kafka message from the inventory-service, see docs/contracts.md. */
public record StockReserved(Long orderId, Long userId) {}
