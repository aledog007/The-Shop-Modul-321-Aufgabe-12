package ch.theshop.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Checks that every path reaches the right service. Each service is replaced by its own WireMock
 * server that answers with its name, Eureka is replaced by a fixed list of instances.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "eureka.client.enabled=false")
class GatewayRoutingTest {

  private static final List<String> SERVICES = List.of(
      "account-service", "inventory-service", "cart-service", "wishlist-service", "order-service");

  private static final Map<String, WireMockServer> FAKE_SERVICES = SERVICES.stream()
      .collect(Collectors.toMap(Function.identity(), GatewayRoutingTest::startFakeService));

  private final HttpClient client = HttpClient.newHttpClient();

  @LocalServerPort
  private int gatewayPort;

  @DynamicPropertySource
  static void serviceInstances(DynamicPropertyRegistry registry) {
    FAKE_SERVICES.forEach((name, server) -> registry.add(
        "spring.cloud.discovery.client.simple.instances." + name + "[0].uri", server::baseUrl));
  }

  @BeforeEach
  void resetRequests() {
    FAKE_SERVICES.values().forEach(WireMockServer::resetRequests);
  }

  @AfterAll
  static void stopFakeServices() {
    FAKE_SERVICES.values().forEach(WireMockServer::stop);
  }

  @ParameterizedTest
  @CsvSource({
      "/api/auth/login,                  account-service",
      "/api/products,                    inventory-service",
      "/api/products/1,                  inventory-service",
      "/api/inventory/reservations/42,   inventory-service",
      "/api/cart,                        cart-service",
      "/api/cart/items/1,                cart-service",
      "/api/wishlist,                    wishlist-service",
      "/api/orders/7,                    order-service"
  })
  void forwardsPathUnchangedToTheRightService(String path, String expectedService)
      throws Exception {
    HttpResponse<String> response = get(path);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).isEqualTo(expectedService);
    FAKE_SERVICES.get(expectedService).verify(1, anyRequestedFor(urlEqualTo(path)));
  }

  @Test
  void unknownPathIsNotForwarded() throws Exception {
    HttpResponse<String> response = get("/api/unknown");

    assertThat(response.statusCode()).isEqualTo(404);
    FAKE_SERVICES.values().forEach(server ->
        assertThat(server.getAllServeEvents()).isEmpty());
  }

  private HttpResponse<String> get(String path) throws Exception {
    HttpRequest request = HttpRequest.newBuilder(
        URI.create("http://localhost:" + gatewayPort + path))
        .header("Authorization", "Bearer " + TestTokens.validFor("42"))
        .build();
    return client.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private static WireMockServer startFakeService(String name) {
    WireMockServer server = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    server.start();
    server.stubFor(com.github.tomakehurst.wiremock.client.WireMock.any(anyUrl())
        .willReturn(aResponse().withStatus(200).withBody(name)));
    return server;
  }
}
