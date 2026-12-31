package ch.theshop.order;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Receives the answer of the inventory-service to an order. */
@Component
public class StockListener {

  private final OrderService orderService;

  StockListener(OrderService orderService) {
    this.orderService = orderService;
  }

  @KafkaListener(topics = "stock-reserved")
  void stockReserved(StockReserved event) {
    orderService.confirmOrder(event.orderId());
  }

  @KafkaListener(topics = "stock-rejected")
  void stockRejected(StockRejected event) {
    orderService.rejectOrder(event.orderId());
  }
}
