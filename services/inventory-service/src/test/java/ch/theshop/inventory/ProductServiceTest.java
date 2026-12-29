package ch.theshop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductServiceTest {

  private final ProductRepository productRepository = mock(ProductRepository.class);
  private final ProductService productService = new ProductService(productRepository);

  @BeforeEach
  void saveReturnsTheProduct() {
    when(productRepository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));
  }

  @Test
  void restockAddsQuantityToStock() {
    Product cup = cupWithStock(3);
    when(productRepository.findById(1L)).thenReturn(Optional.of(cup));

    Product restocked = productService.restock(1L, 5);

    assertThat(restocked.getStock()).isEqualTo(8);
    verify(productRepository).save(cup);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -3})
  void restockRejectsQuantityOfZeroOrLess(int quantity) {
    Product cup = cupWithStock(3);
    when(productRepository.findById(1L)).thenReturn(Optional.of(cup));

    assertThatThrownBy(() -> productService.restock(1L, quantity))
        .isInstanceOf(InvalidQuantityException.class);
    assertThat(cup.getStock()).isEqualTo(3);
    verify(productRepository, never()).save(any());
  }

  @Test
  void restockOfUnknownProductFails() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService.restock(99L, 5))
        .isInstanceOf(ProductNotFoundException.class);
    verify(productRepository, never()).save(any());
  }

  @Test
  void findingUnknownProductFails() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService.findById(99L))
        .isInstanceOf(ProductNotFoundException.class);
  }

  private static Product cupWithStock(int stock) {
    return new Product("Tasse", "Weisse Kaffeetasse", new BigDecimal("19.90"), stock);
  }
}
