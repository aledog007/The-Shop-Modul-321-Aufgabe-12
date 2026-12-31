package ch.theshop.inventory;

/** Kafka message to the order-service and cart-service, see docs/contracts.md. */
public record StockReserved(Long orderId, Long userId) {}
