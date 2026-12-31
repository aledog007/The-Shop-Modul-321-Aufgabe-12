package ch.theshop.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.http.HttpHeader;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Who gets through the gateway, and which user id the services see. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "eureka.client.enabled=false")
class GatewaySecurityTest {

  /** Plays all services behind the gateway. */
  @RegisterExtension
  static final WireMockExtension services =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private final HttpClient client = HttpClient.newHttpClient();

  @LocalServerPort private int gatewayPort;

  @DynamicPropertySource
  static void useSimulatedServices(DynamicPropertyRegistry registry) {
    for (String name : List.of("account", "inventory", "cart", "wishlist", "order")) {
      registry.add(
          "spring.cloud.discovery.client.simple.instances." + name + "-service[0].uri",
          services::baseUrl);
    }
  }

  @BeforeEach
  void servicesAnswerOk() {
    services.stubFor(any(anyUrl()).willReturn(ok()));
  }

  @ParameterizedTest
  @CsvSource({
    "GET, /api/cart",
    "GET, /api/wishlist",
    "GET, /api/orders",
    "POST, /api/orders",
    "GET, /api/inventory/reservations/7",
    "PUT, /api/products/1/stock"
  })
  void withoutTokenIsUnauthorizedAndNotForwarded(String method, String path) throws Exception {
    assertThat(send(request(method, path))).isEqualTo(401);
    assertThat(services.getAllServeEvents()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "POST, /api/auth/login",
    "POST, /api/auth/register",
    "GET, /api/products",
    "GET, /api/products/1"
  })
  void publicPathsWorkWithoutToken(String method, String path) throws Exception {
    assertThat(send(request(method, path))).isEqualTo(200);
  }

  // Docker checks the health without a token, otherwise "docker compose up --wait" would fail
  @Test
  void healthIsPublic() throws Exception {
    assertThat(send(request("GET", "/actuator/health"))).isEqualTo(200);
  }

  static Stream<String> invalidTokens() {
    Instant inOneHour = Instant.now().plusSeconds(3600);
    Instant oneHourAgo = Instant.now().minusSeconds(3600);
    return Stream.of(
        "not-a-token",
        TestTokens.create("42", "another-secret-another-secret-123", inOneHour),
        TestTokens.create("42", TestTokens.SECRET, oneHourAgo));
  }

  @ParameterizedTest
  @MethodSource("invalidTokens")
  void invalidTokenIsUnauthorizedAndNotForwarded(String token) throws Exception {
    assertThat(send(request("GET", "/api/cart").header("Authorization", "Bearer " + token)))
        .isEqualTo(401);
    assertThat(services.getAllServeEvents()).isEmpty();
  }

  @Test
  void validTokenIsForwardedWithTheUserId() throws Exception {
    assertThat(send(withTokenOfUser42("GET", "/api/cart"))).isEqualTo(200);

    assertThat(forwardedUserId().values()).containsExactly("42");
  }

  @Test
  void fakeUserIdIsReplacedByTheOneFromTheToken() throws Exception {
    assertThat(send(withTokenOfUser42("GET", "/api/cart").header("x-user-id", "99")))
        .isEqualTo(200);

    assertThat(forwardedUserId().values()).containsExactly("42");
  }

  @Test
  void fakeUserIdIsRemovedOnPublicPaths() throws Exception {
    assertThat(send(request("GET", "/api/products").header("X-User-Id", "99"))).isEqualTo(200);

    assertThat(forwardedUserId().isPresent()).isFalse();
  }

  // Spring forwards errors internally to /error, which must not ask for a token
  @Test
  void brokenServiceOnPublicPathIsServerErrorAndNotUnauthorized() throws Exception {
    services.stubFor(
        any(anyUrl()).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    assertThat(send(request("GET", "/api/products"))).isGreaterThanOrEqualTo(500);
  }

  private HttpRequest.Builder request(String method, String path) {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + gatewayPort + path))
        .method(method, HttpRequest.BodyPublishers.noBody());
  }

  private HttpRequest.Builder withTokenOfUser42(String method, String path) {
    return request(method, path).header("Authorization", "Bearer " + TestTokens.validFor("42"));
  }

  private int send(HttpRequest.Builder request) throws Exception {
    return client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
  }

  private static HttpHeader forwardedUserId() {
    return services.getAllServeEvents().getFirst().getRequest().header("X-User-Id");
  }
}
