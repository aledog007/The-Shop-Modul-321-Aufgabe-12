package ch.theshop.order;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** Turns the cart of a user into an order. */
@Service
public class OrderService {

  private final CartClient cartClient;
  private final OrderRepository orderRepository;

  OrderService(CartClient cartClient, OrderRepository orderRepository) {
    this.cartClient = cartClient;
    this.orderRepository = orderRepository;
  }

  /** Saves the current cart as a PENDING order. */
  public Order createOrder(Long userId) {
    Cart cart = cartClient.getCart(userId);
    if (cart.items().isEmpty()) {
      throw new EmptyCartException();
    }

    List<OrderItem> orderItems = new ArrayList<>();
    for (CartItem cartItem : cart.items()) {
      orderItems.add(new OrderItem(cartItem));
    }
    return orderRepository.save(new Order(userId, orderItems));
  }
}
