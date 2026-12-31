package ch.theshop.inventory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Reserves the stock for a new order and sends the answer. */
@Component
public class OrderCreatedListener {

  private final ReservationService reservationService;
  private final KafkaTemplate<String, Object> kafkaTemplate;

  OrderCreatedListener(
      ReservationService reservationService, KafkaTemplate<String, Object> kafkaTemplate) {
    this.reservationService = reservationService;
    this.kafkaTemplate = kafkaTemplate;
  }

  @KafkaListener(topics = "order-created")
  void reserveStock(OrderCreated order) {
    try {
      reservationService.reserve(order);
      sendAnswer("stock-reserved", order, new StockReserved(order.orderId(), order.userId()));
    } catch (NotEnoughStockException e) {
      sendAnswer(
          "stock-rejected",
          order,
          new StockRejected(order.orderId(), order.userId(), e.getMessage()));
    }
  }

  private void sendAnswer(String topic, OrderCreated order, Object answer) {
    // join waits for Kafka: if sending fails, the order message is tried again
    kafkaTemplate.send(topic, order.orderId().toString(), answer).join();
  }
}
