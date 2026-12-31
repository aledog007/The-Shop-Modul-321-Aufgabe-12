package ch.theshop.order;

import java.util.ArrayList;
import java.util.List;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/** Turns the cart of a user into an order and keeps its status up to date. */
@Service
public class OrderService {

  private final CartClient cartClient;
  private final OrderRepository orderRepository;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  OrderService(
      CartClient cartClient,
      OrderRepository orderRepository,
      KafkaTemplate<String, Object> kafkaTemplate) {
    this.cartClient = cartClient;
    this.orderRepository = orderRepository;
    this.kafkaTemplate = kafkaTemplate;
  }

  /** Saves the current cart as a PENDING order and asks the inventory-service to reserve it. */
  public Order createOrder(Long userId) {
    Cart cart = cartClient.getCart(userId);
    if (cart.items().isEmpty()) {
      throw new EmptyCartException();
    }

    List<OrderItem> orderItems = new ArrayList<>();
    for (CartItem cartItem : cart.items()) {
      orderItems.add(new OrderItem(cartItem));
    }
    Order order = orderRepository.save(new Order(userId, orderItems));

    // Save first: the answer of the inventory-service must find the order in the database
    // shortcut: if Kafka is down here, the user can get an error, but the order is saved and
    // stays PENDING because the message is lost. An outbox table would fix that
    kafkaTemplate.send("order-created", order.getId().toString(), OrderCreated.from(order));
    return order;
  }

  /** The inventory-service has reserved all items. */
  public void confirmOrder(Long orderId) {
    Order order = orderRepository.findById(orderId).orElseThrow();
    order.confirm();
    orderRepository.save(order);
  }

  /** The inventory-service does not have enough stock. */
  public void rejectOrder(Long orderId) {
    Order order = orderRepository.findById(orderId).orElseThrow();
    order.reject();
    orderRepository.save(order);
  }
}
