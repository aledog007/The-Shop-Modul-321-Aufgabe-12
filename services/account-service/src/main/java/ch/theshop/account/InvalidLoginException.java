package ch.theshop.account;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Same answer for unknown email and wrong password, so nobody can find out which emails exist. */
public class InvalidLoginException extends ResponseStatusException {

  public InvalidLoginException() {
    super(HttpStatus.UNAUTHORIZED, "Email or password is wrong");
  }
}
