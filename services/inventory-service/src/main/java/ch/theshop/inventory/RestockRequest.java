package ch.theshop.inventory;

/** Body of PUT /api/products/{id}/stock. */
public record RestockRequest(int quantity) {}
