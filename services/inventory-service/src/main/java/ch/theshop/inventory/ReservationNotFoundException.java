package ch.theshop.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Nothing is reserved for the order. */
public class ReservationNotFoundException extends ResponseStatusException {

  public ReservationNotFoundException() {
    super(HttpStatus.NOT_FOUND, "Reservation not found");
  }
}
