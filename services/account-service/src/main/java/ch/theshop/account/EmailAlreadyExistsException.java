package ch.theshop.account;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Every email can only be registered once. */
public class EmailAlreadyExistsException extends ResponseStatusException {

  public EmailAlreadyExistsException() {
    super(HttpStatus.CONFLICT, "Email already exists");
  }
}
