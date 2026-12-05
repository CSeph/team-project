package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks the saved-movie adapter's REST queries against the shared project's HTTP transport.
 *
 * <ul>
 *   <li>Input: synthetic account identities and a loopback Supabase endpoint.
 *   <li>Action: sends the existing saved read, upsert, and deletion request forms.
 *   <li>Output: permitted requests retain their captured token; malformed targets never reach HTTP.
 * </ul>
 *
 * <p>SOLID: DIP substitutes transport configuration. Pattern: Adapter integration fixture.
 */
class SupabaseSavedMovieHttpIntegrationTest {
  private static final String OWNER = "11111111-1111-4111-8111-111111111111";
  private HttpServer server;
  private URI project;
  private final AtomicInteger requests = new AtomicInteger();
  private final AtomicReference<String> target = new AtomicReference<>();
  private final AtomicReference<String> authorization = new AtomicReference<>();
  private volatile boolean delayResponse;

  /** Starts an isolated endpoint that records only synthetic requests. */
  @BeforeEach
  void startLoopbackProject() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          requests.incrementAndGet();
          target.set(exchange.getRequestURI().toString());
          authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
          exchange.getRequestBody().readAllBytes();
          try {
            if (delayResponse) {
              Thread.sleep(250);
            }
            final byte[] response = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
          } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
          } finally {
            exchange.close();
          }
        });
    server.start();
    project = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
  }

  /** Releases the loopback endpoint after each independent scenario. */
  @AfterEach
  void stopLoopbackProject() {
    server.stop(0);
  }

  /**
   * Covers all existing cloud saved-movie operations without changing their encoded queries.
   *
   * <ul>
   *   <li>Input: the adapter's owner-filtered GET, composite-key upsert, or filtered DELETE.
   *   <li>Action: sends the request through the shared transport with its captured user token.
   *   <li>Output: the local endpoint receives that exact target and explicit bearer credential.
   * </ul>
   *
   * @param method existing saved-movie HTTP operation
   * @param query existing saved-movie query string
   */
  @ParameterizedTest
  @MethodSource("savedRequests")
  void existingSavedMovieQueriesReachTheProjectWithTheirCapturedOwnerToken(
      String method, String query) throws Exception {
    final String path = "rest/v1/movie_saved_items?" + query;
    assertEquals(200, transport().request(method, path, "owner-token", null, null).statusCode());
    assertEquals("/" + path, target.get());
    assertEquals("Bearer owner-token", authorization.get());
    assertEquals(1, requests.get());
  }

  static Stream<Arguments> savedRequests() {
    return Stream.of(
        Arguments.of(
            "GET",
            "select=user_id,movie_id,metadata,vote_average&user_id=eq."
                + OWNER
                + "&order=saved_at.asc,movie_id.asc&limit=501"),
        Arguments.of("POST", "on_conflict=user_id,movie_id"),
        Arguments.of("DELETE", "user_id=eq." + OWNER + "&movie_id=eq.42"));
  }

  /**
   * Covers existing account/profile and movie lookup queries when saved-query support is added.
   *
   * <ul>
   *   <li>Input: request forms already used by teammates' account and movie adapters.
   *   <li>Action: sends each unchanged request through the shared transport.
   *   <li>Output: the same project endpoint remains reachable with no feature regression.
   * </ul>
   *
   * @param path existing project-relative request target
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "auth/v1/token?grant_type=password",
        "rest/v1/profiles?id=eq.11111111-1111-4111-8111-111111111111",
        "rest/v1/trigger_preferences?user_id=eq.11111111-1111-4111-8111-111111111111&select=*",
        "functions/v1/movie-api?action=search&query=Minions",
        "functions/v1/movie-api?action=details&id=42",
        "functions/v1/movie-api?action=ratings&id=42"
      })
  void existingAccountAndMovieQueriesRemainAllowed(String path) throws Exception {
    assertEquals(200, transport().request("GET", path, "owner-token", null, null).statusCode());
    assertEquals("/" + path, target.get());
  }

  /**
   * Covers malformed owner identifiers, unsafe destinations, and broadened saved-table queries.
   *
   * <ul>
   *   <li>Input: a traversal/absolute target or a query outside the adapter's saved-movie forms.
   *   <li>Action: attempts to send a captured token using that untrusted target.
   *   <li>Output: validation raises an exception before any network request is sent.
   * </ul>
   *
   * @param path malformed or unsupported project-relative target
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "https://example.com/rest/v1/movie_saved_items",
        "//example.com/rest/v1/movie_saved_items",
        "rest/../movie_saved_items",
        "rest/v1/movie_saved_items?on_conflict=id",
        "rest/v1/profiles?on_conflict=user_id,movie_id",
        "rest/v1/movie_saved_items?user_id=eq.not-a-uuid&movie_id=eq.42",
        "rest/v1/movie_saved_items?user_id=eq.11111111-1111-4111-8111-111111111111&movie_id=eq.0",
        "rest/v1/movie_saved_items?user_id=eq.11111111-1111-4111-8111-111111111111&movie_id=eq.-1",
        "rest/v1/movie_saved_items?on_conflict=user_id,movie_id#fragment",
        "rest/v1/movie_saved_items?on_conflict=user_id,movie_id\r\nInjected:header"
      })
  void malformedSavedMovieTargetsAreRejectedBeforeSendingCredentials(String path) {
    assertThrows(
        IllegalArgumentException.class,
        () -> transport().request("GET", path, "owner-token", null, null));
    assertEquals(0, requests.get());
  }

  /**
   * Covers injected clients that could redirect a private bearer token or never time out.
   *
   * <ul>
   *   <li>Input: a redirect-following client or a nonpositive request timeout.
   *   <li>Action: constructs the project transport through its compatibility constructors.
   *   <li>Output: each unsafe transport configuration is rejected before any request.
   * </ul>
   */
  @Test
  void injectedTransportRejectsRedirectsAndNonpositiveTimeouts() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build(),
                project,
                "sb_publishable_fixture"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(
                HttpClient.newHttpClient(), project, "sb_publishable_fixture", Duration.ZERO));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseHttpClient(
                HttpClient.newHttpClient(),
                project,
                "sb_publishable_fixture",
                Duration.ofSeconds(-1)));
  }

  /**
   * Covers unavailable cloud storage when a request exceeds its supplied timeout.
   *
   * <ul>
   *   <li>Input: a slow loopback response and a short injected request timeout.
   *   <li>Action: performs a normal saved-movie read through the transport.
   *   <li>Output: the typed timeout remains available to the saved adapter's IOException handling.
   * </ul>
   */
  @Test
  void injectedTimeoutRemainsAnIoFailureForTheSavedMovieAdapter() {
    delayResponse = true;
    final SupabaseHttpClient http =
        new SupabaseHttpClient(
            HttpClient.newHttpClient(), project, "sb_publishable_fixture", Duration.ofMillis(25));
    assertThrows(
        HttpTimeoutException.class,
        () -> http.request("GET", "rest/v1/movie_saved_items", "owner-token", null, null));
  }

  private SupabaseHttpClient transport() {
    return new SupabaseHttpClient(HttpClient.newHttpClient(), project, "sb_publishable_fixture");
  }
}
