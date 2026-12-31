package ch.theshop.cart;

import java.math.BigDecimal;

/** Product as sent by the inventory-service, see docs/contracts.md. */
public record Product(Long id, String name, BigDecimal price, int stock) {}
