package ch.theshop.cart;

import java.io.Serializable;

/** Primary key of a cart item: every product is at most once in the cart of a user. */
public record CartItemId(Long userId, Long productId) implements Serializable {}
