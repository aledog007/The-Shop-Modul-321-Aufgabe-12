package ch.theshop.inventory;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for reservations. */
public interface ReservationRepository extends JpaRepository<Reservation, ReservationId> {

  List<Reservation> findByOrderId(Long orderId);
}
