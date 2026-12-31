package ch.theshop.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/** Reads the token the same way as the gateway: with the shared secret and HS256. */
class TokenServiceTest {

  private static final String SECRET = "only-for-tests-only-for-tests-123";
  private static final String OTHER_SECRET = "another-secret-another-secret-123";

  private final TokenService tokenService = new TokenService(SECRET);

  @Test
  void tokenContainsUserIdAndEmailAndIsValidForOneHour() {
    String token = tokenService.createToken(42L, "simon@example.com");

    assertThatCode(() -> decode(token, SECRET)).doesNotThrowAnyException();
    Jwt jwt = decode(token, SECRET);
    assertThat(jwt.getSubject()).isEqualTo("42");
    assertThat(jwt.getClaimAsString("email")).isEqualTo("simon@example.com");
    assertThat(jwt.getExpiresAt())
        .isBetween(
            Instant.now().plus(Duration.ofMinutes(59)), Instant.now().plus(Duration.ofMinutes(60)));
  }

  @Test
  void tokenIsNotAcceptedWithAnotherSecret() {
    String token = tokenService.createToken(42L, "simon@example.com");

    // three parts: header.payload.signature
    assertThat(token.split("\\.")).hasSize(3);
    assertThatThrownBy(() -> decode(token, OTHER_SECRET)).isInstanceOf(BadJwtException.class);
  }

  private static Jwt decode(String token, String secret) {
    SecretKeySpec key =
        new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusJwtDecoder.withSecretKey(key).build().decode(token);
  }
}
