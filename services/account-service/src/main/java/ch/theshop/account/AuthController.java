package ch.theshop.account;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Register and login, see docs/contracts.md. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AccountService accountService;

  AuthController(AccountService accountService) {
    this.accountService = accountService;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  AccountResponse register(@Valid @RequestBody Credentials credentials) {
    Account account = accountService.register(credentials.email(), credentials.password());
    return new AccountResponse(account.getId(), account.getEmail());
  }

  // no @Valid: a password that is too short is simply wrong, so 401 and not 400
  @PostMapping("/login")
  TokenResponse login(@RequestBody Credentials credentials) {
    return new TokenResponse(accountService.login(credentials.email(), credentials.password()));
  }
}
