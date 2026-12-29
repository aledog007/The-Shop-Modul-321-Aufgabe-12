package ch.theshop.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Register and login with a real database, see docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class AuthControllerTest {

  private static final String EMAIL = "simon@example.com";
  private static final String PASSWORD = "geheim12"; // 8 characters, the shortest allowed one

  @Autowired private MockMvc mockMvc;
  @Autowired private AccountRepository accountRepository;

  @Value("${jwt.secret}")
  private String secret;

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    accountRepository.deleteAll();
  }

  @Test
  void registerReturnsOnlyIdAndEmail() throws Exception {
    register(EMAIL, PASSWORD)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.email").value(EMAIL))
        .andExpect(jsonPath("$.*", hasSize(2)));

    assertThat(accountRepository.findByEmail(EMAIL)).isPresent();
  }

  @Test
  void loginAfterRegisterReturnsTokenOfThisUser() throws Exception {
    register(EMAIL, PASSWORD).andExpect(status().isCreated());

    String response =
        login(EMAIL, PASSWORD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.*", hasSize(1)))
            .andReturn()
            .getResponse()
            .getContentAsString();

    Long userId = accountRepository.findByEmail(EMAIL).orElseThrow().getId();
    Jwt jwt = decode(JsonPath.read(response, "$.token"));
    assertThat(jwt.getSubject()).isEqualTo(userId.toString());
    assertThat(jwt.getClaimAsString("email")).isEqualTo(EMAIL);
  }

  // 7 characters are too short, BCrypt cannot handle more than 72
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"email\": \"no-email\", \"password\": \"geheim12\"}",
        "{\"password\": \"geheim12\"}",
        "{\"email\": \"simon@example.com\", \"password\": \"geheim1\"}",
        "{\"email\": \"simon@example.com\"}",
        "{\"email\": \"simon@example.com\", \"password\": \""
            + "1234567890123456789012345678901234567890123456789012345678901234567890123\"}"
      })
  void registerWithInvalidDataIsBadRequest(String body) throws Exception {
    postJson("/api/auth/register", body).andExpect(status().isBadRequest());

    assertThat(accountRepository.count()).isZero();
  }

  @Test
  void registerWithAnExistingEmailIsConflict() throws Exception {
    register(EMAIL, PASSWORD).andExpect(status().isCreated());

    register(EMAIL, "anderes12")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Email already exists"));

    assertThat(accountRepository.count()).isEqualTo(1);
  }

  @Test
  void wrongPasswordAndUnknownEmailGetTheSameAnswer() throws Exception {
    register(EMAIL, PASSWORD).andExpect(status().isCreated());

    login(EMAIL, "falsch12")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Email or password is wrong"));
    login("nobody@example.com", PASSWORD)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Email or password is wrong"));
  }

  @Test
  void loginWithoutPasswordIsUnauthorized() throws Exception {
    register(EMAIL, PASSWORD).andExpect(status().isCreated());

    postJson("/api/auth/login", "{\"email\": \"simon@example.com\"}")
        .andExpect(status().isUnauthorized());
  }

  @Test
  void passwordsAreNeverInTheLogs(CapturedOutput output) throws Exception {
    register(EMAIL, PASSWORD).andExpect(status().isCreated());
    register("other@example.com", "kurz123").andExpect(status().isBadRequest());
    login(EMAIL, PASSWORD).andExpect(status().isOk());
    login(EMAIL, "falsch12").andExpect(status().isUnauthorized());

    assertThat(output.getAll()).doesNotContain(PASSWORD, "kurz123", "falsch12");
  }

  private ResultActions register(String email, String password) throws Exception {
    return postJson("/api/auth/register", credentials(email, password));
  }

  private ResultActions login(String email, String password) throws Exception {
    return postJson("/api/auth/login", credentials(email, password));
  }

  private ResultActions postJson(String path, String body) throws Exception {
    return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private static String credentials(String email, String password) {
    return "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password);
  }

  private Jwt decode(String token) {
    SecretKeySpec key =
        new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    return NimbusJwtDecoder.withSecretKey(key).build().decode(token);
  }
}
