package ch.theshop.gateway;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Creates tokens the same way as the account-service, see docs/contracts.md. */
class TestTokens {

  /** Same secret as in src/test/resources/config/application.properties. */
  static final String SECRET = "only-for-tests-only-for-tests-123";

  static String validFor(String userId) {
    return create(userId, SECRET, Instant.now().plusSeconds(3600));
  }

  static String create(String userId, String secret, Instant expiresAt) {
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .subject(userId)
            .claim("email", "simon@example.com")
            .issuedAt(expiresAt.minusSeconds(3600))
            .expiresAt(expiresAt)
            .build();
    SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusJwtEncoder.withSecretKey(key)
        .build()
        .encode(JwtEncoderParameters.from(claims))
        .getTokenValue();
  }
}
