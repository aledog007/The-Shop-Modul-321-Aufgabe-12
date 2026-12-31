package ch.theshop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Allowed: PENDING to CONFIRMED or REJECTED. After that the status is final. */
class OrderTest {

  private final Order order = new Order(42L, List.of());

  @Test
  void pendingOrderCanBeConfirmed() {
    order.confirm();

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
  }

  @Test
  void pendingOrderCanBeRejected() {
    order.reject();

    assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
  }

  @Test
  void rejectedOrderCannotBeConfirmed() {
    order.reject();

    assertThatThrownBy(order::confirm).isInstanceOf(IllegalStateException.class);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
  }

  @Test
  void confirmedOrderCannotBeRejected() {
    order.confirm();

    assertThatThrownBy(order::reject).isInstanceOf(IllegalStateException.class);
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
  }
}
