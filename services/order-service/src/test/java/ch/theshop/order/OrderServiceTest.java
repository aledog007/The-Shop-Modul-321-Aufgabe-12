package ch.theshop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

class OrderServiceTest {

  private static final Long USER_ID = 42L;

  private final CartClient cartClient = mock(CartClient.class);
  private final OrderRepository orderRepository = mock(OrderRepository.class);

  @SuppressWarnings("unchecked") // Java cannot check the generic types of a mock
  private final KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);

  private final OrderService orderService =
      new OrderService(cartClient, orderRepository, kafkaTemplate);

  @BeforeEach
  void saveReturnsTheOrderWithAnId() {
    when(orderRepository.save(any(Order.class)))
        .thenAnswer(
            call -> {
              Order order = call.getArgument(0);
              ReflectionTestUtils.setField(order, "id", 7L); // normally done by the database
              return order;
            });
  }

  @Test
  void createsPendingOrderFromCart() {
    when(cartClient.getCart(USER_ID)).thenReturn(cartWithTotal("44.80"));

    Order order = orderService.createOrder(USER_ID);

    assertThat(order.getUserId()).isEqualTo(USER_ID);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    assertThat(order.getCreatedAt()).isNotNull();
    assertThat(order.getItems()).hasSize(2);
    OrderItem cup = order.getItems().getFirst();
    assertThat(cup.getProductId()).isEqualTo(1L);
    assertThat(cup.getName()).isEqualTo("Tasse");
    assertThat(cup.getUnitPrice()).isEqualByComparingTo("19.90");
    assertThat(cup.getQuantity()).isEqualTo(2);
    verify(orderRepository).save(order);
  }

  @Test
  void calculatesTotalItselfInsteadOfTrustingTheCart() {
    when(cartClient.getCart(USER_ID)).thenReturn(cartWithTotal("0.00"));

    Order order = orderService.createOrder(USER_ID);

    // 2 x 19.90 + 1 x 5.00
    assertThat(order.getTotal()).isEqualByComparingTo("44.80");
  }

  @Test
  void rejectsEmptyCartAndSavesAndSendsNothing() {
    when(cartClient.getCart(USER_ID)).thenReturn(new Cart(USER_ID, List.of(), BigDecimal.ZERO));

    assertThatThrownBy(() -> orderService.createOrder(USER_ID))
        .isInstanceOf(EmptyCartException.class);
    verify(orderRepository, never()).save(any());
    verifyNoInteractions(kafkaTemplate);
  }

  private static Cart cartWithTotal(String total) {
    return new Cart(
        USER_ID,
        List.of(
            new CartItem(1L, "Tasse", new BigDecimal("19.90"), 2, new BigDecimal("39.80")),
            new CartItem(2L, "Teller", new BigDecimal("5.00"), 1, new BigDecimal("5.00"))),
        new BigDecimal(total));
  }
}
