package ch.theshop.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class CartServiceTest {

  private static final Long USER_ID = 42L;
  private static final Product CUP = new Product(1L, "Tasse", new BigDecimal("19.90"), 10);
  private static final Product PLATE = new Product(2L, "Teller", new BigDecimal("0.10"), 10);

  private final InventoryClient inventoryClient = mock(InventoryClient.class);
  private final CartItemRepository cartItemRepository = mock(CartItemRepository.class);
  private final CartService cartService = new CartService(inventoryClient, cartItemRepository);

  @Test
  void totalIsTheSumOfPriceTimesQuantity() {
    when(cartItemRepository.findByUserId(USER_ID))
        .thenReturn(List.of(new CartItem(USER_ID, CUP, 2), new CartItem(USER_ID, PLATE, 3)));

    Cart cart = cartService.getCart(USER_ID);

    // 2 x 19.90 + 3 x 0.10, with double it would be 40.099999999999994
    assertThat(cart.total()).isEqualByComparingTo("40.10");
    assertThat(cart.userId()).isEqualTo(USER_ID);
    assertThat(cart.items()).hasSize(2);
  }

  @Test
  void emptyCartHasTotalZero() {
    when(cartItemRepository.findByUserId(USER_ID)).thenReturn(List.of());

    Cart cart = cartService.getCart(USER_ID);

    assertThat(cart.items()).isEmpty();
    assertThat(cart.total()).isEqualByComparingTo("0");
  }

  @Test
  void addingCopiesNameAndPriceOfTheProduct() {
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(CUP));
    when(cartItemRepository.findByUserIdAndProductId(USER_ID, 1L)).thenReturn(Optional.empty());

    cartService.addItem(USER_ID, 1L, 2);

    ArgumentCaptor<CartItem> saved = ArgumentCaptor.forClass(CartItem.class);
    verify(cartItemRepository).save(saved.capture());
    CartItem item = saved.getValue();
    assertThat(item.getUserId()).isEqualTo(USER_ID);
    assertThat(item.getProductId()).isEqualTo(1L);
    assertThat(item.getName()).isEqualTo("Tasse");
    assertThat(item.getUnitPrice()).isEqualByComparingTo("19.90");
    assertThat(item.getQuantity()).isEqualTo(2);
  }

  @Test
  void addingTheSameProductAgainIncreasesQuantityAndKeepsTheFirstPrice() {
    CartItem cupInCart = new CartItem(USER_ID, CUP, 2);
    Product moreExpensiveCup = new Product(1L, "Tasse", new BigDecimal("25.00"), 10);
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(moreExpensiveCup));
    when(cartItemRepository.findByUserIdAndProductId(USER_ID, 1L))
        .thenReturn(Optional.of(cupInCart));

    cartService.addItem(USER_ID, 1L, 3);

    assertThat(cupInCart.getQuantity()).isEqualTo(5);
    assertThat(cupInCart.getUnitPrice()).isEqualByComparingTo("19.90");
    verify(cartItemRepository).save(cupInCart);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -3})
  void addingRejectsQuantityOfZeroOrLess(int quantity) {
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(CUP));

    assertThatThrownBy(() -> cartService.addItem(USER_ID, 1L, quantity))
        .isInstanceOf(InvalidQuantityException.class);
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void addingUnknownProductFails() {
    when(inventoryClient.getProduct(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> cartService.addItem(USER_ID, 99L, 1))
        .isInstanceOf(ProductNotFoundException.class);
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void removingProductThatIsNotInTheCartFails() {
    when(cartItemRepository.findByUserIdAndProductId(USER_ID, 1L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> cartService.removeItem(USER_ID, 1L))
        .isInstanceOf(ItemNotInCartException.class);
    verify(cartItemRepository, never()).delete(any());
  }

  @Test
  void addingExactlyTheAvailableStockIsAllowed() {
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(cupWithStock(5)));

    cartService.addItem(USER_ID, 1L, 5);

    verify(cartItemRepository).save(any());
  }

  @Test
  void addingMoreThanTheStockFails() {
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(cupWithStock(5)));

    assertThatThrownBy(() -> cartService.addItem(USER_ID, 1L, 6))
        .isInstanceOf(NotEnoughStockException.class);
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void quantityAlreadyInTheCartCountsForTheStock() {
    CartItem cupInCart = new CartItem(USER_ID, CUP, 3);
    when(inventoryClient.getProduct(1L)).thenReturn(Optional.of(cupWithStock(5)));
    when(cartItemRepository.findByUserIdAndProductId(USER_ID, 1L))
        .thenReturn(Optional.of(cupInCart));

    // 3 + 3 = 6, but there are only 5
    assertThatThrownBy(() -> cartService.addItem(USER_ID, 1L, 3))
        .isInstanceOf(NotEnoughStockException.class);
    assertThat(cupInCart.getQuantity()).isEqualTo(3);
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void clearingDeletesAllItemsOfTheUser() {
    List<CartItem> items =
        List.of(new CartItem(USER_ID, CUP, 2), new CartItem(USER_ID, PLATE, 3));
    when(cartItemRepository.findByUserId(USER_ID)).thenReturn(items);

    cartService.clearCart(USER_ID);

    verify(cartItemRepository).deleteAll(items);
  }

  private static Product cupWithStock(int stock) {
    return new Product(1L, "Tasse", new BigDecimal("19.90"), stock);
  }
}
