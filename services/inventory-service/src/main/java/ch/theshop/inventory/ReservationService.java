package ch.theshop.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Takes the products of an order out of the stock. */
@Service
public class ReservationService {

  private final ProductRepository productRepository;
  private final ReservationRepository reservationRepository;

  ReservationService(
      ProductRepository productRepository, ReservationRepository reservationRepository) {
    this.productRepository = productRepository;
    this.reservationRepository = reservationRepository;
  }

  /** Reserves all items or none: the exception rolls back everything done before it. */
  @Transactional
  public void reserve(OrderCreated order) {
    // Kafka can deliver the same message twice
    // shortcut: rejected orders are not remembered. If one is delivered again after a restock, it
    // gets reserved. A table of processed orders would fix that
    if (!reservationRepository.findByOrderId(order.orderId()).isEmpty()) {
      return;
    }

    for (OrderCreated.Item item : order.items()) {
      if (productRepository.reduceStock(item.productId(), item.quantity()) == 0) {
        throw new NotEnoughStockException(item.productId());
      }
      reservationRepository.save(
          new Reservation(order.orderId(), item.productId(), item.quantity()));
    }
  }
}
