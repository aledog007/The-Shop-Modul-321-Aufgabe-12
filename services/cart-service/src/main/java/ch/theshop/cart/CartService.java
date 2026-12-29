package ch.theshop.cart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Adds and removes products and calculates the total. */
@Service
public class CartService {

  private final InventoryClient inventoryClient;
  private final CartItemRepository cartItemRepository;

  CartService(InventoryClient inventoryClient, CartItemRepository cartItemRepository) {
    this.inventoryClient = inventoryClient;
    this.cartItemRepository = cartItemRepository;
  }

  /** The total is calculated on every read and never saved, so it is always up to date. */
  public Cart getCart(Long userId) {
    List<CartItem> items = cartItemRepository.findByUserId(userId);

    BigDecimal total = BigDecimal.ZERO;
    for (CartItem item : items) {
      total = total.add(item.getLineTotal());
    }
    return new Cart(userId, items, total);
  }

  /** Adds a new line, or increases the quantity if the product is already in the cart. */
  public Cart addItem(Long userId, Long productId, int quantity) {
    if (quantity <= 0) {
      throw new InvalidQuantityException();
    }

    Product product =
        inventoryClient.getProduct(productId).orElseThrow(ProductNotFoundException::new);
    Optional<CartItem> existing =
        cartItemRepository.findByUserIdAndProductId(userId, productId);

    int alreadyInCart = existing.map(CartItem::getQuantity).orElse(0);
    if (quantity > product.stock() - alreadyInCart) {
      throw new NotEnoughStockException();
    }

    if (existing.isPresent()) {
      CartItem item = existing.get();
      item.addQuantity(quantity);
      cartItemRepository.save(item);
    } else {
      cartItemRepository.save(new CartItem(userId, product, quantity));
    }
    return getCart(userId);
  }

  /** Removes the whole line, no matter how big the quantity is. */
  public Cart removeItem(Long userId, Long productId) {
    CartItem item =
        cartItemRepository
            .findByUserIdAndProductId(userId, productId)
            .orElseThrow(ItemNotInCartException::new);
    cartItemRepository.delete(item);
    return getCart(userId);
  }

  /** Removes everything from the cart of the user. */
  public void clearCart(Long userId) {
    cartItemRepository.deleteAll(cartItemRepository.findByUserId(userId));
  }
}
