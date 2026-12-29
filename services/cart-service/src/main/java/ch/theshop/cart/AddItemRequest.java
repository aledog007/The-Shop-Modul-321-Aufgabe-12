package ch.theshop.cart;

/** Body of POST /api/cart/items. */
public record AddItemRequest(long productId, int quantity) {}
