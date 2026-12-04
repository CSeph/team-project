package data_access.supabase;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Sends bounded JSON requests to one Supabase project without retaining a user's session.
 *
 * <ul>
 *   <li>Input: composition supplies a project URL/public key; adapters supply request data.
 *   <li>Action: validates the destination and headers, then sends one bounded HTTP request.
 *   <li>Output: adapters receive status, headers, and response text for their own failure mapping.
 * </ul>
 *
 * <p>SOLID: SRP separates transport from movie and saved-collection rules. Pattern: Adapter; the
 * bounded body subscriber is a Decorator of the JDK subscriber.
 */
public final class SupabaseHttpClient {
  private static final Set<String> METHODS =
      Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD");
  private final HttpClient client;
  private final URI project;
  private final String publishableKey;
  private final Duration timeout;

  /**
   * Configures one project with a fifteen-second request timeout.
   *
   * <ul>
   *   <li>Input: application composition supplies a client, project origin, and public client key.
   *   <li>Action: delegates destination and credential validation to the explicit-timeout
   *       constructor.
   *   <li>Output: movie and saved-collection adapters share this transport.
   * </ul>
   *
   * <p>SOLID: DIP leaves adapter composition outside business rules. Pattern: Adapter construction.
   *
   * @param client HTTP client that never follows redirects
   * @param projectUrl HTTPS project origin, or loopback HTTP for tests
   * @param publishableKey public publishable or legacy anonymous key, never a privileged key
   */
  public SupabaseHttpClient(HttpClient client, URI projectUrl, String publishableKey) {
    this(client, projectUrl, publishableKey, Duration.ofSeconds(15));
  }

  /**
   * Validates the project origin, public credential, and timeout before any request.
   *
   * <ul>
   *   <li>Input: composition supplies HTTPS origin/public configuration and a positive timeout.
   *   <li>Action: rejects redirects, embedded URL credentials, and privileged client keys.
   *   <li>Output: request adapters receive a transport confined to that project origin.
   * </ul>
   *
   * <p>SOLID: SRP confines transport configuration to this adapter. Pattern: Adapter construction.
   *
   * @param client HTTP client that never follows redirects
   * @param projectUrl project origin without a path, query, fragment, or user information
   * @param publishableKey public client key supplied by composition
   * @param timeout positive per-request timeout
   */
  public SupabaseHttpClient(
      HttpClient client, URI projectUrl, String publishableKey, Duration timeout) {
    this.client = Objects.requireNonNull(client);
    Objects.requireNonNull(projectUrl);
    this.timeout = Objects.requireNonNull(timeout);
    final boolean loopback =
        "http".equalsIgnoreCase(projectUrl.getScheme())
            && ("127.0.0.1".equals(projectUrl.getHost())
                || "localhost".equals(projectUrl.getHost())
                || "[::1]".equals(projectUrl.getHost()));
    final String path = projectUrl.getRawPath();
    if (!("https".equalsIgnoreCase(projectUrl.getScheme()) || loopback)
        || projectUrl.getHost() == null
        || projectUrl.getUserInfo() != null
        || projectUrl.getRawQuery() != null
        || projectUrl.getRawFragment() != null
        || (path != null && !path.isEmpty() && !"/".equals(path))
        || projectUrl.getPort() == 0
        || projectUrl.getPort() > 65535
        || client.followRedirects() != HttpClient.Redirect.NEVER
        || timeout.isZero()
        || timeout.isNegative()) {
      throw new IllegalArgumentException(
          "Use a project HTTPS origin, no redirects, and a positive timeout.");
    }
    final String key = header(publishableKey, false);
    if (key == null || privilegedKey(key)) {
      throw new IllegalArgumentException(
          "Use a Supabase public client key, never a secret or service-role key.");
    }
    this.publishableKey = key;
    this.project =
        URI.create(projectUrl.toString().endsWith("/") ? projectUrl.toString() : projectUrl + "/");
  }

  /**
   * Executes one project-relative JSON request with an optional captured user token.
   *
   * <ul>
   *   <li>Input: an adapter supplies a method, encoded API path, immutable token, JSON body, and
   *       Prefer.
   *   <li>Action: adds apikey and JSON headers; only a supplied user token becomes Bearer
   *       authorization.
   *   <li>Output: the caller receives a response bounded to eight MiB, or an IO/interruption
   *       failure.
   * </ul>
   *
   * <p>SOLID: SRP leaves HTTP-status interpretation to each adapter. Pattern: Adapter. An
   * interrupted request preserves the thread's interrupt flag and is not retried automatically.
   *
   * @param method one of GET, POST, PUT, PATCH, DELETE, or HEAD
   * @param relativePath API path with safe path segments and optional already-encoded query
   * @param accessToken captured user token, or null/empty for a public request
   * @param body JSON request text, or null for no body
   * @param prefer optional PostgREST Prefer header
   * @return bounded response without interpreting its status
   * @throws IOException when connection, timeout, or response-size handling fails
   * @throws InterruptedException when the caller interrupts the request
   */
  public HttpResponse<String> request(
      String method, String relativePath, String accessToken, String body, String prefer)
      throws IOException, InterruptedException {
    if (method == null || !METHODS.contains(method)) {
      throw new IllegalArgumentException("Use a supported HTTP method.");
    }
    final URI relative;
    try {
      relative = URI.create(Objects.requireNonNull(relativePath));
    } catch (IllegalArgumentException | NullPointerException exception) {
      throw new IllegalArgumentException("Use a project-relative API path.");
    }
    final String query = relative.getRawQuery();
    if (relative.isAbsolute()
        || relative.getRawAuthority() != null
        || relative.getRawFragment() != null
        || relative.getRawPath() == null
        || !relative.getRawPath().matches("[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")
        || (query != null && !"grant_type=password".equals(query))){
      throw new IllegalArgumentException(
          "Use a project-relative API path without traversal or fragments.");
    }
    final String token = header(accessToken, false);
    if (token != null && privilegedBearer(token)) {
      throw new IllegalArgumentException(
          "Use an authenticated user token, never a privileged Supabase credential.");
    }
    final String preference = header(prefer, true);
    final HttpRequest.Builder request =
        HttpRequest.newBuilder(project.resolve(relative))
            .timeout(timeout)
            .header("apikey", publishableKey)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json");
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    if (preference != null) {
      request.header("Prefer", preference);
    }
    request.method(
        method,
        body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body));
    try {
      return client.send(request.build(), info -> new BoundedBodySubscriber());
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw exception;
    }
  }

  /**
   * Validates optional header text without including that text in an exception.
   *
   * <ul>
   *   <li>Input: request construction supplies a credential or optional Prefer value.
   *   <li>Action: rejects controls and non-ASCII text and treats absent/blank text as omitted.
   *   <li>Output: header construction receives a safe value or an input failure.
   * </ul>
   *
   * <p>SOLID: SRP keeps header validation local to transport. Pattern: Adapter helper.
   *
   * @param value caller-supplied header value
   * @param allowSpaces whether ordinary spaces are valid within the header
   * @return the validated value or null when no value was supplied
   */
  private static String header(String value, boolean allowSpaces) {
    if (value == null) {
      return null;
    }
    if (value.chars().anyMatch(character -> character < 32 || character > 126)) {
      throw new IllegalArgumentException("A Supabase header contains invalid characters.");
    }
    if (value.isBlank()) {
      return null;
    }
    if (!allowSpaces && value.indexOf(' ') >= 0) {
      throw new IllegalArgumentException("A Supabase credential contains invalid whitespace.");
    }
    return value;
  }

  /**
   * Recognizes server/provider secret keys and privileged legacy JWT roles.
   *
   * <ul>
   *   <li>Input: constructor validation supplies a syntactically safe client-key value.
   *   <li>Action: rejects Supabase/DTDD secret prefixes and any legacy role other than anon.
   *   <li>Output: the constructor accepts only nonprivileged client configuration.
   * </ul>
   *
   * <p>SOLID: SRP prevents privileged configuration from entering client transport. Pattern:
   * Adapter.
   *
   * @param key candidate public key
   * @return whether the candidate identifies a privileged credential
   */
  private static boolean privilegedKey(String key) {
    if (key.startsWith("sb_secret_") || key.startsWith("service_role") || key.startsWith("ddd_")) {
      return true;
    }
    final Object role = legacyRole(key);
    return role != null && !"anon".equals(role);
  }

  /**
   * Rejects obvious privileged credentials supplied where a user token belongs.
   *
   * <ul>
   *   <li>Input: request validation supplies a syntactically safe authorization credential.
   *   <li>Action: rejects secret prefixes and known privileged JWT roles while allowing user roles.
   *   <li>Output: only nonprivileged candidates can reach the Bearer header.
   * </ul>
   *
   * <p>SOLID: SRP contains credential misuse checks in transport. Pattern: Adapter helper. This is
   * defensive role inspection, not signature verification; Supabase must still verify every token.
   *
   * @param token candidate user authorization credential
   * @return whether this candidate obviously identifies a privileged credential
   */
  private static boolean privilegedBearer(String token) {
    final Object role = legacyRole(token);
    return token.startsWith("sb_secret_")
        || token.startsWith("ddd_")
        || token.startsWith("service_role")
        || "service_role".equals(role)
        || "postgres".equals(role)
        || "supabase_admin".equals(role);
  }

  /**
   * Reads an unverified legacy JWT role solely to detect obvious configuration mistakes.
   *
   * <ul>
   *   <li>Input: public-key or Bearer validation supplies a credential candidate.
   *   <li>Action: decodes only a three-segment token's claims without logging its contents.
   *   <li>Output: credential validation receives the optional role; the server verifies
   *       authenticity.
   * </ul>
   *
   * <p>SOLID: SRP shares parsing while keeping public-key and user-token policies distinct.
   * Pattern: Adapter helper.
   *
   * @param token credential candidate, which need not be a JWT
   * @return unverified role, or null for absent/unreadable claims
   */
  private static Object legacyRole(String token) {
    final String[] segments = token.split("\\.", -1);
    if (segments.length != 3) {
      return null;
    }
    try {
      final JSONObject claims =
          new JSONObject(
              new String(Base64.getUrlDecoder().decode(segments[1]), StandardCharsets.UTF_8));
      return claims.opt("role");
    } catch (IllegalArgumentException | JSONException exception) {
      return null;
    }
  }

  /**
   * Decorates text subscription with a byte bound before JSON parsing.
   *
   * <ul>
   *   <li>Input: the HTTP client supplies body buffers and subscription callbacks.
   *   <li>Action: cancels oversized responses while delegating accepted buffers to the JDK.
   *   <li>Output: request completion receives bounded UTF-8 text or IOException.
   * </ul>
   *
   * <p>SOLID: OCP adds a bound without changing the JDK subscriber. Pattern: Decorator.
   */
  private static final class BoundedBodySubscriber implements HttpResponse.BodySubscriber<String> {
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private final HttpResponse.BodySubscriber<String> delegate =
        HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
    private Flow.Subscription subscription;
    private int received;
    private boolean finished;

    /** {@inheritDoc} */
    @Override
    public CompletionStage<String> getBody() {
      return delegate.getBody();
    }

    /** {@inheritDoc} */
    @Override
    public void onSubscribe(Flow.Subscription upstream) {
      if (subscription != null) {
        upstream.cancel();
        return;
      }
      subscription = upstream;
      delegate.onSubscribe(upstream);
    }

    /** {@inheritDoc} */
    @Override
    public void onNext(List<ByteBuffer> buffers) {
      if (finished) {
        return;
      }
      for (ByteBuffer buffer : buffers) {
        if (buffer.remaining() > MAX_BYTES - received) {
          finished = true;
          subscription.cancel();
          delegate.onError(new IOException("Supabase response exceeds eight MiB."));
          return;
        }
        received += buffer.remaining();
      }
      delegate.onNext(buffers);
    }

    /** {@inheritDoc} */
    @Override
    public void onError(Throwable failure) {
      if (!finished) {
        finished = true;
        delegate.onError(failure);
      }
    }

    /** {@inheritDoc} */
    @Override
    public void onComplete() {
      if (!finished) {
        finished = true;
        delegate.onComplete();
      }
    }
  }
}
