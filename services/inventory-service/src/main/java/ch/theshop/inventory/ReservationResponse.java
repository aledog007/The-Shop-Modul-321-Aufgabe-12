package ch.theshop.inventory;

import java.util.List;

/** Answer of GET /api/inventory/reservations/{orderId}. */
public record ReservationResponse(Long orderId, List<Reservation> items) {}
