package ch.theshop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Messages to and from the inventory-service, with a real Kafka. See docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
class OrderEventsTest {

  private static final Duration TIMEOUT = Duration.ofSeconds(20);
  private static final CartItem CUPS =
      new CartItem(1L, "Tasse", new BigDecimal("19.90"), 2, new BigDecimal("39.80"));

  @Autowired private OrderService orderService;
  @Autowired private OrderRepository orderRepository;
  @Autowired private KafkaTemplate<String, Object> kafkaTemplate;
  @Autowired private ConsumerFactory<String, String> consumerFactory;
  @MockitoBean private CartClient cartClient;

  @Test
  void newOrderIsSentToTheInventory() throws Exception {
    when(cartClient.getCart(42L))
        .thenReturn(new Cart(42L, List.of(CUPS), new BigDecimal("39.80")));

    Long orderId = orderService.createOrder(42L).getId();

    try (Consumer<String, String> inventory = consumerFactory.createConsumer("test", "")) {
      inventory.subscribe(List.of("order-created"));
      ConsumerRecord<String, String> message =
          KafkaTestUtils.getSingleRecord(inventory, "order-created", TIMEOUT);

      assertThat(message.key()).isEqualTo(orderId.toString());
      // true = strict: a missing or additional field fails, the inventory-service reads this JSON
      JSONAssert.assertEquals(
          """
          {"orderId": %d, "userId": 42, "items": [{"productId": 1, "quantity": 2}]}
          """
              .formatted(orderId),
          message.value(),
          true);
    }
  }

  @Test
  void reservedStockConfirmsTheOrder() {
    Long orderId = savePendingOrder();

    kafkaTemplate.send(
        "stock-reserved", orderId.toString(), Map.of("orderId", orderId, "userId", 42));

    awaitStatus(orderId, OrderStatus.CONFIRMED);
  }

  @Test
  void rejectedStockRejectsTheOrder() {
    Long orderId = savePendingOrder();

    sendStockRejected(orderId);

    awaitStatus(orderId, OrderStatus.REJECTED);
  }

  @Test
  void forbiddenStatusChangeIsSkippedAndDoesNotBlockTheNextMessage() {
    Order confirmed = new Order(42L, List.of(new OrderItem(CUPS)));
    confirmed.confirm();
    Long confirmedId = orderRepository.save(confirmed).getId();
    Long nextId = savePendingOrder();

    sendStockRejected(confirmedId);
    sendStockRejected(nextId);

    awaitStatus(nextId, OrderStatus.REJECTED);
    assertThat(statusOf(confirmedId)).isEqualTo(OrderStatus.CONFIRMED);
  }

  private Long savePendingOrder() {
    return orderRepository.save(new Order(42L, List.of(new OrderItem(CUPS)))).getId();
  }

  private void sendStockRejected(Long orderId) {
    kafkaTemplate.send(
        "stock-rejected",
        orderId.toString(),
        Map.of("orderId", orderId, "userId", 42, "reason", "not enough stock for product 1"));
  }

  private void awaitStatus(Long orderId, OrderStatus expected) {
    await()
        .atMost(TIMEOUT)
        .untilAsserted(() -> assertThat(statusOf(orderId)).isEqualTo(expected));
  }

  private OrderStatus statusOf(Long orderId) {
    return orderRepository.findById(orderId).orElseThrow().getStatus();
  }
}
