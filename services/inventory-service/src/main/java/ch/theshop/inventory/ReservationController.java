package ch.theshop.inventory;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Shows what is reserved for an order, see docs/contracts.md. */
@RestController
public class ReservationController {

  private final ReservationRepository reservationRepository;

  ReservationController(ReservationRepository reservationRepository) {
    this.reservationRepository = reservationRepository;
  }

  @GetMapping("/api/inventory/reservations/{orderId}")
  ReservationResponse get(@PathVariable Long orderId) {
    List<Reservation> items = reservationRepository.findByOrderId(orderId);
    if (items.isEmpty()) {
      throw new ReservationNotFoundException();
    }
    return new ReservationResponse(orderId, items);
  }
}
