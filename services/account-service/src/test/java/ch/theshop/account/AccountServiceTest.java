package ch.theshop.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AccountServiceTest {

  private static final String EMAIL = "simon@example.com";
  private static final String PASSWORD = "geheim12";

  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
  private final AccountRepository accountRepository = mock(AccountRepository.class);
  private final TokenService tokenService = mock(TokenService.class);
  private final AccountService accountService =
      new AccountService(accountRepository, tokenService);

  @Test
  void registerSavesThePasswordOnlyAsBcryptHash() {
    accountService.register(EMAIL, PASSWORD);

    ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
    verify(accountRepository).save(saved.capture());
    Account account = saved.getValue();
    assertThat(account.getEmail()).isEqualTo(EMAIL);
    assertThat(account.getPasswordHash()).doesNotContain(PASSWORD);
    assertThat(passwordEncoder.matches(PASSWORD, account.getPasswordHash())).isTrue();
  }

  @Test
  void registerRejectsAnEmailThatAlreadyExists() {
    when(accountRepository.existsByEmail(EMAIL)).thenReturn(true);

    assertThatThrownBy(() -> accountService.register(EMAIL, PASSWORD))
        .isInstanceOf(EmailAlreadyExistsException.class);
    verify(accountRepository, never()).save(any());
  }

  @Test
  void loginWithTheRightPasswordReturnsAToken() {
    Account account = savedAccount();
    when(tokenService.createToken(account.getId(), EMAIL)).thenReturn("header.payload.signature");

    assertThat(accountService.login(EMAIL, PASSWORD)).isEqualTo("header.payload.signature");
  }

  @Test
  void loginWithAWrongPasswordFails() {
    savedAccount();

    assertThatThrownBy(() -> accountService.login(EMAIL, "falsch12"))
        .isInstanceOf(InvalidLoginException.class);
    verifyNoInteractions(tokenService);
  }

  @Test
  void loginWithAnUnknownEmailFails() {
    when(accountRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> accountService.login(EMAIL, PASSWORD))
        .isInstanceOf(InvalidLoginException.class);
    verifyNoInteractions(tokenService);
  }

  private Account savedAccount() {
    Account account = new Account(EMAIL, passwordEncoder.encode(PASSWORD));
    when(accountRepository.findByEmail(EMAIL)).thenReturn(Optional.of(account));
    return account;
  }
}
