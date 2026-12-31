package ch.theshop.cart;

/** Kafka message from the inventory-service, see docs/contracts.md. */
public record StockReserved(Long orderId, Long userId) {}
