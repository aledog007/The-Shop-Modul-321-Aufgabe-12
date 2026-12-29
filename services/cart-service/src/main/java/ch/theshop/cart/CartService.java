package ch.theshop.cart;

import java.util.List;

/** Adds and removes products and calculates the total. Not implemented yet. */
public class CartService {

  CartService(InventoryClient inventoryClient, CartItemRepository cartItemRepository) {}

  public Cart getCart(Long userId) {
    return new Cart(userId, List.of(), null);
  }

  public Cart addItem(Long userId, Long productId, int quantity) {
    return getCart(userId);
  }

  public Cart removeItem(Long userId, Long productId) {
    return getCart(userId);
  }
}
