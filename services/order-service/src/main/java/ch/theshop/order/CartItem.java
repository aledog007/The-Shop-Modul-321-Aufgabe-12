package ch.theshop.order;

import java.math.BigDecimal;

/** One line of the cart as sent by the cart-service. */
public record CartItem(
    Long productId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}
