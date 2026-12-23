package ch.theshop.order;

import java.math.BigDecimal;
import java.util.List;

/** Cart as sent by the cart-service, see docs/contracts.md. */
public record Cart(Long userId, List<CartItem> items, BigDecimal total) {}
