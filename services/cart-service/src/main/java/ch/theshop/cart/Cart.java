package ch.theshop.cart;

import java.math.BigDecimal;
import java.util.List;

/** Cart of a user. The order-service reads this JSON, see docs/contracts.md. */
public record Cart(Long userId, List<CartItem> items, BigDecimal total) {}
