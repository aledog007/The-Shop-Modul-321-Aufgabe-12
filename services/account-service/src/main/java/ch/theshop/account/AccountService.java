package ch.theshop.account;

/** Registers users and checks their login. Not implemented yet. */
public class AccountService {

  AccountService(AccountRepository accountRepository, TokenService tokenService) {}

  public Account register(String email, String password) {
    return null;
  }

  /** Returns a token. */
  public String login(String email, String password) {
    return null;
  }
}
