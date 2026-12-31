package ch.theshop.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

/** Clears the cart after an order, with a real Kafka. The JSON is defined in docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
class StockReservedListenerTest {

  private static final Duration TIMEOUT = Duration.ofSeconds(20);

  @Autowired private KafkaTemplate<String, String> kafkaTemplate;
  @Autowired private CartItemRepository cartItemRepository;

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    cartItemRepository.deleteAll();
  }

  @Test
  void clearsOnlyTheCartOfTheUserWhoOrdered() {
    saveItem(42L, 1L);
    saveItem(42L, 2L);
    saveItem(99L, 1L);

    kafkaTemplate.send("stock-reserved", "7", "{\"orderId\": 7, \"userId\": 42}");

    await()
        .atMost(TIMEOUT)
        .untilAsserted(() -> assertThat(cartItemRepository.findByUserId(42L)).isEmpty());
    assertThat(cartItemRepository.findByUserId(99L)).hasSize(1);
  }

  @Test
  void brokenMessageDoesNotBlockTheNextOne() {
    saveItem(42L, 1L);

    kafkaTemplate.send("stock-reserved", "8", "this is not JSON");
    kafkaTemplate.send("stock-reserved", "9", "{\"orderId\": 9, \"userId\": 42}");

    await()
        .atMost(TIMEOUT)
        .untilAsserted(() -> assertThat(cartItemRepository.findByUserId(42L)).isEmpty());
  }

  private void saveItem(Long userId, Long productId) {
    Product product = new Product(productId, "Teller", new BigDecimal("5.00"), 10);
    cartItemRepository.save(new CartItem(userId, product, 1));
  }
}
