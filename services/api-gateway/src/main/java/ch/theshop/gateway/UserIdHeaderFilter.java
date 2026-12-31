package ch.theshop.gateway;

import org.springframework.cloud.gateway.server.mvc.filter.HttpHeadersFilter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Tells the services who the user is. The gateway applies this to every forwarded request.
 *
 * <p>A header sent by the client is always removed, so nobody can pretend to be someone else.
 */
@Component
public class UserIdHeaderFilter implements HttpHeadersFilter.RequestHttpHeadersFilter {

  private static final String USER_ID = "X-User-Id";

  @Override
  public HttpHeaders apply(HttpHeaders headers, ServerRequest request) {
    HttpHeaders result = HttpHeaders.copyOf(headers);
    result.remove(USER_ID);
    // The name of the principal is "sub" from the token. Without a token there is no principal
    request.principal().ifPresent(user -> result.set(USER_ID, user.getName()));
    return result;
  }
}
