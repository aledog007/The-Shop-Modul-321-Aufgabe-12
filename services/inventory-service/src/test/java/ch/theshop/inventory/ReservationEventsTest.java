package ch.theshop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

/** Order comes in, answer goes out, with a real Kafka. The JSON is defined in docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class ReservationEventsTest {

  private static final Duration TIMEOUT = Duration.ofSeconds(20);

  @Autowired private MockMvc mockMvc;
  @Autowired private KafkaTemplate<String, Object> kafkaTemplate;
  @Autowired private ConsumerFactory<String, String> consumerFactory;
  @Autowired private ProductRepository productRepository;
  @Autowired private ReservationRepository reservationRepository;

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    reservationRepository.deleteAll();
    productRepository.deleteAll();
  }

  @Test
  void enoughStockIsAnsweredWithStockReservedAndShownByTheEndpoint() throws Exception {
    Long cup = saveCups(10);

    sendOrder(7, cup, 2);

    List<String> answers = readAnswers("stock-reserved", 7, 1);
    JSONAssert.assertEquals("{\"orderId\": 7, \"userId\": 42}", answers.getFirst(), true);
    mockMvc
        .perform(get("/api/inventory/reservations/7"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    "{\"orderId\": 7, \"items\": [{\"productId\": %d, \"quantity\": 2}]}"
                        .formatted(cup),
                    JsonCompareMode.STRICT));
  }

  @Test
  void notEnoughStockIsAnsweredWithStockRejected() throws Exception {
    Long cup = saveCups(1);

    sendOrder(8, cup, 2);

    List<String> answers = readAnswers("stock-rejected", 8, 1);
    JSONAssert.assertEquals(
        "{\"orderId\": 8, \"userId\": 42, \"reason\": \"not enough stock for product %d\"}"
            .formatted(cup),
        answers.getFirst(),
        true);
    assertThat(productRepository.findById(cup).orElseThrow().getStock()).isEqualTo(1);
  }

  // the second answer matters: the first one is missing if the service crashed before sending it
  @Test
  void sameOrderTwiceIsAnsweredTwiceButReservedOnce() {
    Long cup = saveCups(10);

    sendOrder(9, cup, 2);
    sendOrder(9, cup, 2);

    assertThat(readAnswers("stock-reserved", 9, 2)).hasSize(2);
    assertThat(productRepository.findById(cup).orElseThrow().getStock()).isEqualTo(8);
  }

  @Test
  void orderWithoutReservationIsNotFound() throws Exception {
    mockMvc
        .perform(get("/api/inventory/reservations/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Reservation not found"));
  }

  private void sendOrder(int orderId, Long productId, int quantity) {
    kafkaTemplate.send(
        "order-created",
        String.valueOf(orderId),
        Map.of(
            "orderId", orderId,
            "userId", 42,
            "items", List.of(Map.of("productId", productId, "quantity", quantity))));
  }

  /** Waits until there are enough answers with this order id as key. */
  private List<String> readAnswers(String topic, int orderId, int count) {
    List<String> answers = new ArrayList<>();
    try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-" + orderId, "")) {
      consumer.subscribe(List.of(topic));
      await()
          .atMost(TIMEOUT)
          .until(
              () -> {
                for (ConsumerRecord<String, String> answer : consumer.poll(Duration.ofMillis(200))) {
                  if (answer.key().equals(String.valueOf(orderId))) {
                    answers.add(answer.value());
                  }
                }
                return answers.size() >= count;
              });
    }
    return answers;
  }

  private Long saveCups(int stock) {
    Product cups = new Product("Tasse", "Weisse Kaffeetasse", new BigDecimal("19.90"), stock);
    return productRepository.save(cups).getId();
  }
}
