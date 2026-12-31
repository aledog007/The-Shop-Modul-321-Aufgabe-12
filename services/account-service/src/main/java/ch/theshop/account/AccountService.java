package ch.theshop.account;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/** Registers users and checks their login. */
@Service
public class AccountService {

  private final AccountRepository accountRepository;
  private final TokenService tokenService;
  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  AccountService(AccountRepository accountRepository, TokenService tokenService) {
    this.accountRepository = accountRepository;
    this.tokenService = tokenService;
  }

  /** Saves a new account. Only the hash of the password is stored. */
  public Account register(String email, String password) {
    if (accountRepository.existsByEmail(email)) {
      throw new EmailAlreadyExistsException();
    }
    return accountRepository.save(new Account(email, passwordEncoder.encode(password)));
  }

  /** Returns a token if email and password are right. */
  public String login(String email, String password) {
    Account account =
        accountRepository.findByEmail(email).orElseThrow(InvalidLoginException::new);
    if (!passwordEncoder.matches(password, account.getPasswordHash())) {
      throw new InvalidLoginException();
    }
    return tokenService.createToken(account.getId(), account.getEmail());
  }
}
