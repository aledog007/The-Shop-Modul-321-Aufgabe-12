package ch.theshop.inventory;

import java.io.Serializable;

/** Primary key of a reservation: every product is at most once in an order. */
public record ReservationId(Long orderId, Long productId) implements Serializable {}
