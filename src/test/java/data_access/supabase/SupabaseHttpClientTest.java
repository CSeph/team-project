package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Loopback integration tests for bounded Supabase requests and credential/destination validation.
 */
class SupabaseHttpClientTest {
  private HttpServer server;
  private ExecutorService executor;
  private URI project;
  private volatile String response = "[]";
  private volatile int status = 200;
  private volatile long delayMillis;
  private final AtomicInteger requests = new AtomicInteger();
  private final AtomicReference<String> key = new AtomicReference<>();
  private final AtomicReference<String> authorization = new AtomicReference<>();
  private final AtomicReference<String> prefer = new AtomicReference<>();
  private final AtomicReference<String> body = new AtomicReference<>();
  private final AtomicReference<String> method = new AtomicReference<>();
  private final AtomicReference<URI> target = new AtomicReference<>();

  @BeforeEach
  void start() throws IOException {
    executor = Executors.newCachedThreadPool();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.setExecutor(executor);
    server.createContext(
        "/",
        exchange -> {
          requests.incrementAndGet();
          key.set(exchange.getRequestHeaders().getFirst("apikey"));
          authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
          prefer.set(exchange.getRequestHeaders().getFirst("Prefer"));
          method.set(exchange.getRequestMethod());
          target.set(exchange.getRequestURI());
          body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
          try {
            if (delayMillis > 0) {
              Thread.sleep(delayMillis);
            }
            final byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", "/redirect-target");
            exchange.sendResponseHeaders(status, bytes.length);
            for (int offset = 0; offset < bytes.length; offset += 8192) {
              exchange
                  .getResponseBody()
                  .write(bytes, offset, Math.min(8192, bytes.length - offset));
            }
          } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
          } finally {
            exchange.close();
          }
        });
    server.start();
    project = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
  }

  @AfterEach
  void stop() {
    server.stop(0);
    executor.shutdownNow();
  }

  /**
   * Scenario: a public movie search uses the configured project credential without a user token.
   *
   * <ul>
   *   <li>Input: public client configuration and a project-relative function query.
   *   <li>Action: send GET with an encoded URL inside the query value.
   *   <li>Output: apikey and fallback Bearer carry the public key, and the encoded query stays
   *       within the selected project without putting credentials into its URI.
   * </ul>
   */
  @Test
  void publicMovieRequestsUseThePublicKeyAndCurrentBearerFallback() throws Exception {
    final SupabaseHttpClient http = transport();
    assertEquals(
        "[]",
        http.request(
                "GET",
                "functions/v1/movie-api?action=search&query=https%3A%2F%2Fexample.com",
                null,
                null,
                null)
            .body());
    assertEquals("sb_publishable_test-only", key.get());
    assertEquals("Bearer sb_publishable_test-only", authorization.get());
    assertFalse(target.get().toString().contains("sb_publishable"));
    assertEquals("action=search&query=https%3A%2F%2Fexample.com", target.get().getRawQuery());
    http.request("GET", "rest/v1/movie_saved_items", "", null, "");
    assertEquals("Bearer sb_publishable_test-only", authorization.get());
    assertNull(prefer.get());
  }

  /**
   * Checks a saved-collection write with a captured user token.
   *
   * <ul>
   *   <li>Input: JSON containing Unicode, an explicit token, and an upsert preference.
   *   <li>Action: send POST through the shared transport.
   *   <li>Output: the server receives the exact method/body/headers and no credential in its URI.
   * </ul>
   */
  @Test
  void jsonWritesCarryOnlyTheExplicitCapturedToken() throws Exception {
    final String json = "{\"name\":\"Café 用户\"}";
    transport()
        .request(
            "POST",
            "rest/v1/movie_saved_items",
            "alice-test-token",
            json,
            "resolution=merge-duplicates,return=minimal");
    assertEquals("POST", method.get());
    assertEquals(json, body.get());
    assertEquals("Bearer alice-test-token", authorization.get());
    assertEquals("resolution=merge-duplicates,return=minimal", prefer.get());
    assertFalse(target.get().toString().contains("alice-test-token"));
  }

  /**
   * Checks a user JWT separately from public client-key configuration.
   *
   * <ul>
   *   <li>Input: a synthetic JWT whose role is authenticated and a separate public client key.
   *   <li>Action: send a request with that explicit user token.
   *   <li>Output: the token reaches Bearer authorization while apikey remains the public key.
   * </ul>
   */
  @Test
  void authenticatedUserTokensAreAcceptedAsBearerCredentials() throws Exception {
    final String token = legacyKey("authenticated");
    transport().request("GET", "rest/v1/movie_saved_items", token, null, null);
    assertEquals("Bearer " + token, authorization.get());
    assertEquals("sb_publishable_test-only", key.get());
    assertEquals(1, requests.get());
  }

  /**
   * Checks privileged credentials accidentally supplied as user authorization.
   *
   * <ul>
   *   <li>Input: a synthetic Supabase/DTDD secret or a JWT with a privileged database role.
   *   <li>Action: request a collection using that candidate as its Bearer token.
   *   <li>Output: validation rejects it before HTTP and does not echo the credential.
   * </ul>
   *
   * @param candidate modern secret or legacy privileged-role fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "sb_secret_test-only",
        "ddd_synthetic",
        "service_role",
        "postgres",
        "supabase_admin"
      })
  void privilegedBearerCredentialsAreRejectedBeforeHttp(String candidate) {
    final String token =
        candidate.startsWith("sb_secret_") || candidate.startsWith("ddd_")
            ? candidate
            : legacyKey(candidate);
    final IllegalArgumentException failure =
        assertThrows(
            IllegalArgumentException.class,
            () -> transport().request("GET", "rest/v1/movie_saved_items", token, null, null));
    assertFalse(failure.getMessage().contains(token));
    assertEquals(0, requests.get());
  }

  /**
   * Checks destinations that could redirect credentials away from the selected project.
   *
   * <ul>
   *   <li>Input: an absolute, traversal, encoded, fragmented, or otherwise unsafe request path.
   *   <li>Action: attempt a request against the fixed project transport.
   *   <li>Output: validation fails before the loopback server receives any request.
   * </ul>
   *
   * @param path unsafe relative request target supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "https://example.com/rest/v1/movies",
        "//example.com/path",
        "/rest/v1/movies",
        "../rest/v1/movies",
        "rest/../movies",
        "rest/%2e%2e/movies",
        "rest/%252e%252e/movies",
        "rest/%2fmovies",
        "rest\\movies",
        "rest/v1/movies#fragment",
        "rest/v1/",
        "?query=only"
      })
  void unsafeRequestTargetsFailBeforeSendingCredentials(String path) {
    assertThrows(
        IllegalArgumentException.class,
        () -> transport().request("GET", path, "test-token", null, null));
    assertEquals(0, requests.get());
  }

  /**
   * Checks untrusted method and header text.
   *
   * <ul>
   *   <li>Input: a value containing controls, non-ASCII text, or an unsupported method.
   *   <li>Action: use the value as token, Prefer header, and HTTP method separately.
   *   <li>Output: each invalid input fails before HTTP and never appears in the public error.
   * </ul>
   *
   * @param invalid untrusted header or method fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"bad\nheader", "bad\rheader", "bad\theader", "bad\u0000header", "clé"})
  void invalidHeadersAndMethodsFailWithoutEchoingTheirValues(String invalid) {
    final SupabaseHttpClient http = transport();
    final IllegalArgumentException failure =
        assertThrows(
            IllegalArgumentException.class,
            () -> http.request("GET", "rest/v1/movie_saved_items", invalid, null, null));
    assertFalse(failure.getMessage().contains(invalid));
    assertThrows(
        IllegalArgumentException.class,
        () -> http.request("GET", "rest/v1/movie_saved_items", null, null, invalid));
    assertThrows(
        IllegalArgumentException.class,
        () -> http.request(invalid, "rest/v1/movie_saved_items", null, null, null));
    assertEquals(0, requests.get());
  }

  /**
   * Checks invalid or privileged client-key configuration.
   *
   * <ul>
   *   <li>Input: blank, modern secret, service-role, or malformed header credentials.
   *   <li>Action: construct a project transport.
   *   <li>Output: no transport accepts a privileged or invalid key and no request is sent.
   * </ul>
   *
   * @param invalid nonpublic or malformed synthetic key supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        " ",
        "sb_secret_test-only",
        "ddd_synthetic",
        "service_role_test-only",
        "bad key",
        "bad\nkey",
        "bad\tkey",
        "clé"
      })
  void privilegedAndMalformedClientKeysAreRejected(String invalid) {
    assertThrows(
        IllegalArgumentException.class,
        () -> new SupabaseHttpClient(HttpClient.newHttpClient(), project, invalid));
    assertEquals(0, requests.get());
  }

  /**
   * Checks legacy public and privileged JWT key roles.
   *
   * <ul>
   *   <li>Input: unsigned synthetic legacy JWTs identifying anon and service_role roles.
   *   <li>Action: construct transports using each candidate as its client key.
   *   <li>Output: anon is usable as apikey while service_role is rejected before HTTP.
   * </ul>
   */
  @Test
  void legacyAnonymousKeysAreAcceptedButServiceRoleKeysAreRejected() throws Exception {
    new SupabaseHttpClient(HttpClient.newHttpClient(), project, legacyKey("anon"))
        .request("GET", "rest/v1/movie_saved_items", null, null, null);
    assertEquals(legacyKey("anon"), key.get());
    assertEquals("Bearer " + legacyKey("anon"), authorization.get());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(HttpClient.newHttpClient(), project, legacyKey("service_role")));
  }

  /**
   * Checks insecure and ambiguous project roots.
   *
   * <ul>
   *   <li>Input: an external HTTP URL, embedded credentials, path, query, fragment, or invalid
   *       port.
   *   <li>Action: construct the shared transport with that origin.
   *   <li>Output: configuration fails before any request or header disclosure.
   * </ul>
   *
   * @param url invalid project origin supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://example.com",
        "https://user:password@example.com",
        "https://example.com/functions/v1/movie-api",
        "https://example.com?query=value",
        "https://example.com#fragment",
        "http:///missing-host",
        "https://example.com:0",
        "https://example.com:65536",
        "file:///tmp/project"
      })
  void unsafeProjectOriginsAreRejected(String url) {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(
                HttpClient.newHttpClient(), URI.create(url), "sb_publishable_test-only"));
  }

  /**
   * Checks redirect and timeout policies supplied by composition.
   *
   * <ul>
   *   <li>Input: a redirect-following client or a zero/negative timeout.
   *   <li>Action: construct the project transport.
   *   <li>Output: unsafe configuration is rejected before HTTP.
   * </ul>
   */
  @Test
  void redirectingClientsAndNonpositiveTimeoutsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build(),
                project,
                "sb_publishable_test-only"));
    for (Duration timeout : new Duration[] {Duration.ZERO, Duration.ofSeconds(-1)}) {
      assertThrows(
          IllegalArgumentException.class,
          () ->
              new SupabaseHttpClient(
                  HttpClient.newHttpClient(), project, "sb_publishable_test-only", timeout));
    }
  }

  /**
   * Checks an HTTP redirect returned by a project endpoint.
   *
   * <ul>
   *   <li>Input: HTTP 302 with a Location header from the loopback server.
   *   <li>Action: send one request through a nonredirecting client.
   *   <li>Output: the caller receives 302 and no follow-up request sends its credentials elsewhere.
   * </ul>
   */
  @Test
  void responseStatusesAreReturnedWithoutFollowingRedirects() throws Exception {
    status = 302;
    assertEquals(
        302,
        transport().request("GET", "rest/v1/movie_saved_items", null, null, null).statusCode());
    assertEquals(1, requests.get());
  }

  /**
   * Checks the byte boundary before JSON consumers receive a response.
   *
   * <ul>
   *   <li>Input: body buffers totaling exactly eight MiB, then one additional byte.
   *   <li>Action: retrieve each body through the bounded subscriber.
   *   <li>Output: the exact limit succeeds and the oversized response raises IOException.
   * </ul>
   */
  @Test
  void responseLimitCountsBytesAcrossBuffers() throws Exception {
    response = "x".repeat(8 * 1024 * 1024);
    assertEquals(
        response.length(),
        transport().request("GET", "rest/v1/movie_saved_items", null, null, null).body().length());
    response += "x";
    assertThrows(
        IOException.class,
        () -> transport().request("GET", "rest/v1/movie_saved_items", null, null, null));
  }

  /**
   * Checks timeout and refused-connection transport failures.
   *
   * <ul>
   *   <li>Input: a slow response followed by the same endpoint after its server is stopped.
   *   <li>Action: send a request with a short timeout, then with a normal timeout.
   *   <li>Output: timeout remains typed and unavailable transport remains IOException.
   * </ul>
   */
  @Test
  void timeoutsAndUnavailableConnectionsRemainIoFailures() {
    delayMillis = 250;
    final SupabaseHttpClient shortTimeout =
        new SupabaseHttpClient(
            HttpClient.newHttpClient(), project, "sb_publishable_test-only", Duration.ofMillis(30));
    assertThrows(
        HttpTimeoutException.class,
        () -> shortTimeout.request("GET", "rest/v1/movie_saved_items", null, null, null));
    server.stop(0);
    assertThrows(
        IOException.class,
        () -> transport().request("GET", "rest/v1/movie_saved_items", null, null, null));
  }

  /**
   * Scenario: an interrupted HTTP call propagates cancellation to the calling adapter.
   *
   * <ul>
   *   <li>Input: an already interrupted calling thread and a valid request.
   *   <li>Action: invoke the blocking transport and clear the test flag in finally.
   *   <li>Output: InterruptedException reaches the caller, which is responsible for restoring its
   *       interrupt flag; the fixture clears any remaining flag before other tests execute.
   * </ul>
   */
  @Test
  void interruptedRequestsPropagateCancellationToTheCallingAdapter() {
    final SupabaseHttpClient http = transport();
    Thread.currentThread().interrupt();
    try {
      assertThrows(
          InterruptedException.class,
          () -> http.request("GET", "rest/v1/movie_saved_items", null, null, null));
    } finally {
      Thread.interrupted();
    }
  }

  /**
   * Scenario: nonempty whitespace or controls must not be mistaken for an omitted credential.
   *
   * <ul>
   *   <li>Input: a credential consisting of spaces, controls, DEL, or an embedded space.
   *   <li>Action: supplies it as a user token and as the configured public client key.
   *   <li>Output: validation rejects it before HTTP without reflecting the supplied text.
   * </ul>
   *
   * @param invalid malformed credential supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {" ", "\t", "\n", "\r", "\u0000", "\u007f", "token space"})
  void nonemptyInvalidCredentialsCannotBecomePublicFallbackRequests(String invalid) {
    final IllegalArgumentException failure =
        assertThrows(
            IllegalArgumentException.class,
            () -> transport().request("GET", "rest/v1/movie_saved_items", invalid, null, null));
    assertFalse(failure.getMessage().chars().anyMatch(value -> value < 32 || value > 126));
    if (invalid.length() > 1) {
      assertFalse(failure.getMessage().contains(invalid));
    }
    assertThrows(
        IllegalArgumentException.class,
        () -> new SupabaseHttpClient(HttpClient.newHttpClient(), project, invalid));
    assertEquals(0, requests.get());
  }

  /**
   * Scenario: valid Prefer syntax retains its ASCII spacing when header validation is tightened.
   *
   * <ul>
   *   <li>Input: a public client key, opaque fixture token, and two comma-separated preferences.
   *   <li>Action: sends a JSON write with a space after the preference separator.
   *   <li>Output: the exact header and captured user token reach the selected project.
   * </ul>
   */
  @Test
  void validPreferenceSpacingAndOpaqueUserTokensRemainUsable() throws Exception {
    final String preference = "resolution=merge-duplicates, return=minimal";
    transport().request("POST", "rest/v1/movie_saved_items", "alice-test-token", "{}", preference);
    assertEquals(preference, prefer.get());
    assertEquals("Bearer alice-test-token", authorization.get());
    assertEquals(1, requests.get());
  }

  /**
   * Scenario: a public opaque key can coincidentally contain a word used in secret-key names.
   *
   * <ul>
   *   <li>Input: a publishable key whose opaque suffix contains the substring secret.
   *   <li>Action: constructs the client and issues a public request.
   *   <li>Output: prefix/role screening preserves the public credential without a false rejection.
   * </ul>
   */
  @Test
  void publishableOpaqueKeySuffixDoesNotDetermineItsPrivilege() throws Exception {
    final String publishable = "sb_publishable_secret_is_only_an_opaque_fixture_suffix";
    new SupabaseHttpClient(HttpClient.newHttpClient(), project, publishable)
        .request("GET", "rest/v1/movie_saved_items", null, null, null);
    assertEquals(publishable, key.get());
    assertEquals("Bearer " + publishable, authorization.get());
    assertEquals(1, requests.get());
  }

  /**
   * Scenario: URI parsing fails before origin validation when configuration contains unsafe text.
   *
   * <ul>
   *   <li>Input: malformed string URLs containing user-information or an invalid escape.
   *   <li>Action: invokes the existing string-based constructor.
   *   <li>Output: a generic configuration error omits the URL and no request is sent.
   * </ul>
   *
   * @param invalid malformed project URL supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"https://user:credential@bad host", "https://example.com/%private"})
  void malformedStringOriginsDoNotExposeConfigurationInParserErrors(String invalid) {
    final IllegalArgumentException failure =
        assertThrows(
            IllegalArgumentException.class,
            () -> new SupabaseHttpClient(invalid, "sb_publishable_test-only"));
    assertFalse(failure.getMessage().contains(invalid));
    assertNull(failure.getCause());
    assertEquals(0, requests.get());
  }

  /**
   * Scenario: rejecting invalid port ranges must retain valid explicit port boundaries.
   *
   * <ul>
   *   <li>Input: secure project origins with the lowest or highest valid explicit port.
   *   <li>Action: validates configuration without making a request.
   *   <li>Output: both origins remain usable and the fixture receives no network traffic.
   * </ul>
   *
   * @param port valid inclusive port boundary
   */
  @ParameterizedTest
  @ValueSource(ints = {1, 65535})
  void validExplicitPortBoundariesRemainConfigurable(int port) {
    assertDoesNotThrow(
        () -> new SupabaseHttpClient("https://example.com:" + port, "sb_publishable_test-only"));
    assertEquals(0, requests.get());
  }

  private SupabaseHttpClient transport() {
    return new SupabaseHttpClient(HttpClient.newHttpClient(), project, "sb_publishable_test-only");
  }

  private String legacyKey(String role) {
    final String claims = "{\"role\":\"" + role + "\"}";
    return "header."
        + Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(claims.getBytes(StandardCharsets.UTF_8))
        + ".signature";
  }
}
