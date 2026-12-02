package movie_api.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import com.sun.net.httpserver.HttpServer;
import data_access.movie.DoesTheDogDieMovieDataAccessObject;
import entity.movie.Movie;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/** Loopback HTTP integration across transport, parsing, use cases, and JSON output. */
class MovieHttpIntegrationTest {
  private static final String ITEM =
      "{\"id\":42,\"name\":\"Test Movie\",\"itemTypeId\":15,"
          + "\"overview\":\"A description\",\"releaseYear\":2020,\"genres\":[\"Mystery\"],"
          + "\"posterImage\":null,\"runtimeMinutes\":90,\"topicItemStats\":[]}";
  private HttpServer server;
  private ExecutorService executor;
  private URI base;
  private volatile String search = "[" + ITEM + "]";
  private volatile String details = ITEM;
  private volatile String ratings = "[]";
  private volatile int status = 200;
  private volatile int ratingsStatus = 200;
  private volatile long delayMillis;
  private volatile String retryAfter;
  private volatile boolean disconnectRatings;
  private final List<URI> requests = new CopyOnWriteArrayList<>();
  private final AtomicReference<String> keyHeader = new AtomicReference<>();

  @BeforeEach
  void start() throws IOException {
    executor = Executors.newCachedThreadPool();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.setExecutor(executor);
    server.createContext(
        "/api/v3/items",
        exchange -> {
          requests.add(exchange.getRequestURI());
          keyHeader.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
          final String path = exchange.getRequestURI().getPath();
          final boolean isRatings = path.endsWith("/ratings");
          if (isRatings && disconnectRatings) {
            exchange.close();
            return;
          }
          final String body = isRatings ? ratings : path.equals("/api/v3/items") ? search : details;
          final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          try {
            if (delayMillis > 0) {
              Thread.sleep(delayMillis);
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", "/redirect-target");
            if (retryAfter != null) {
              exchange.getResponseHeaders().set("Retry-After", retryAfter);
            }
            exchange.sendResponseHeaders(isRatings ? ratingsStatus : status, bytes.length);
            exchange.getResponseBody().write(bytes);
          } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
          } finally {
            exchange.close();
          }
        });
    server.start();
    base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v3/");
  }

  @AfterEach
  void stop() {
    server.stop(0);
    executor.shutdownNow();
  }

  /**
   * Scenario: A title with Unicode, spaces and query delimiters plus mixed media.
   *
   * <ul>
   *   <li>Given: a title with Unicode, spaces and query delimiters plus mixed media.
   *   <li>When: search sends the title to the loopback provider.
   *   <li>Then: only movies are returned and the key stays in its header, never the URL.
   * </ul>
   */
  @Test
  void encodesUnicodeAndQueryDelimitersWithoutPuttingKeyInUrl() {
    search = "[" + ITEM + ",{\"id\":7,\"name\":\"A book\",\"itemTypeId\":14}]";
    final DoesTheDogDieMovieDataAccessObject api = gateway();
    assertEquals(1, api.searchByTitle("  Test & café ?  ").size());
    assertEquals("q=Test+%26+caf%C3%A9+%3F", requests.get(0).getRawQuery());
    assertEquals("test-key", keyHeader.get());
    assertFalse(requests.get(0).toString().contains("test-key"));
    assertEquals(List.of("Mystery"), api.getAvailableGenres());
  }

  /**
   * Scenario: A search item and a rating with native provider fields.
   *
   * <ul>
   *   <li>Given: a search item and a rating with native provider fields.
   *   <li>When: search and selected details pass through both use cases to JSON.
   *   <li>Then: IDs, metadata and ratings survive exactly three HTTP requests.
   * </ul>
   */
  @Test
  void selectedMovieFlowsThroughBothUseCasesToNativeJson() {
    ratings = "[{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1,\"cueDescription\":\"A cue\"}]";
    final DoesTheDogDieMovieDataAccessObject api = gateway();
    final interface_adapter.movie_api.MovieJsonOutput output =
        new MovieApiFactory(api, api).jsonOutput();
    final int id = output.search("Test").getJSONArray("items").getJSONObject(0).getInt("id");
    final JSONObject movie = output.details(Integer.toString(id));
    assertEquals("Test Movie", movie.getString("name"));
    assertEquals(90, movie.getInt("runtimeMinutes"));
    assertEquals(153, movie.getJSONArray("ratings").getJSONObject(0).getInt("topicId"));
    assertEquals(3, requests.size());
  }

  /**
   * Scenario: A non-success HTTP status, including a redirect.
   *
   * <ul>
   *   <li>Given: a non-success HTTP status, including a redirect.
   *   <li>When: the adapter requests movie search.
   *   <li>Then: a service failure is reported without following redirects or claiming no match.
   * </ul>
   *
   * @param responseStatus non-success HTTP status supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(ints = {401, 403, 429, 500, 503, 302})
  void statusErrorsAreDistinctFromNotFoundAndNeverRedirect(int responseStatus) {
    status = responseStatus;
    final MovieDataAccessException failure =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
    assertFalse(failure instanceof MovieNotFoundException);
    assertEquals(1, requests.size());
  }

  /**
   * Scenario: HTTP 404, an empty search and a search containing only books.
   *
   * <ul>
   *   <li>Given: HTTP 404, an empty search and a search containing only books.
   *   <li>When: movie retrieval evaluates each missing-movie case.
   *   <li>Then: each produces the agreed MovieNotFoundException.
   * </ul>
   */
  @Test
  void notFoundHttpAndEmptySearchHaveTheAgreedErrorType() {
    status = 404;
    assertThrows(MovieNotFoundException.class, () -> gateway().getMovie("42"));
    status = 200;
    search = "[]";
    assertThrows(MovieNotFoundException.class, () -> gateway().searchByTitle("missing"));
    search = "[{\"id\":1,\"name\":\"Only book\",\"itemTypeId\":14}]";
    assertThrows(MovieNotFoundException.class, () -> gateway().searchByTitle("book"));
  }

  /**
   * Scenario: Malformed JSON, invalid item shapes or duplicate movie identities.
   *
   * <ul>
   *   <li>Given: malformed JSON, invalid item shapes or duplicate movie identities.
   *   <li>When: search decodes the provider response.
   *   <li>Then: invalid data fails instead of being published as movie results.
   * </ul>
   *
   * @param response invalid response body supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "not json",
        "{}",
        "[null]",
        "[4]",
        "[{\"id\":0,\"name\":\"A\",\"itemTypeId\":15}]",
        "[{\"id\":42,\"name\":\"A\",\"itemTypeId\":15},"
            + "{\"id\":42,\"name\":\"B\",\"itemTypeId\":15}]"
      })
  void malformedAndDuplicateSearchResponsesAreRejected(String response) {
    search = response;
    assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
  }

  /**
   * Scenario: A null, blank, negative, overflowing or path-like movie ID.
   *
   * <ul>
   *   <li>Given: a null, blank, negative, overflowing or path-like movie ID.
   *   <li>When: selected details validate the input.
   *   <li>Then: the request fails before any HTTP call is made.
   * </ul>
   *
   * @param id untrusted movie identity supplied by the caller
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {" ", "0", "-1", "../42", "42?x=1", "42/ratings", "9223372036854775808", "1.2"})
  void invalidIdsAreRejectedBeforeHttp(String id) {
    assertThrows(MovieDataAccessException.class, () -> gateway().getMovie(id));
    assertTrue(requests.isEmpty());
  }

  /**
   * Scenario: A missing credential or null/overlong title.
   *
   * <ul>
   *   <li>Given: a missing credential or null/overlong title.
   *   <li>When: the adapter validates the request.
   *   <li>Then: invalid input is rejected without contacting the provider.
   * </ul>
   */
  @Test
  void missingKeyAndOverlongQueriesAreRejectedBeforeHttp() {
    final DoesTheDogDieMovieDataAccessObject noKey =
        new DoesTheDogDieMovieDataAccessObject(
            HttpClient.newHttpClient(), null, base, Duration.ofSeconds(2));
    assertThrows(MovieDataAccessException.class, () -> noKey.searchByTitle("Test"));
    assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("x".repeat(201)));
    assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle(null));
    assertTrue(requests.isEmpty());
  }

  /**
   * Scenario: An item whose ID differs from the selection or whose category is not Movie.
   *
   * <ul>
   *   <li>Given: an item whose ID differs from the selection or whose category is not Movie.
   *   <li>When: the details endpoint returns that item.
   *   <li>Then: incorrect metadata is rejected before presentation.
   * </ul>
   */
  @Test
  void mismatchedDetailIdentityAndWrongMediaAreNotPublished() {
    details = ITEM.replace("\"id\":42", "\"id\":43");
    assertThrows(MovieDataAccessException.class, () -> gateway().getMovie("42"));
    details = ITEM.replace("\"itemTypeId\":15", "\"itemTypeId\":14");
    assertThrows(MovieNotFoundException.class, () -> gateway().getMovie("42"));
  }

  /**
   * Scenario: Invalid report JSON, report identities or duplicate report IDs.
   *
   * <ul>
   *   <li>Given: invalid report JSON, report identities or duplicate report IDs.
   *   <li>When: details retrieve optional community reports.
   *   <li>Then: metadata remains usable and report availability is explicitly unknown.
   * </ul>
   *
   * @param response invalid response body supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "not-json",
        "{}",
        "[{\"id\":1,\"itemId\":43,\"topicId\":153,\"yes\":1}]",
        "[{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1},"
            + "{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1}]"
      })
  void invalidOptionalReportsPreserveMetadataAndExposeUnavailableStatus(String response) {
    ratings = response;
    final Movie movie = gateway().getMovie("42");
    assertEquals("Test Movie", movie.getTitle());
    assertEquals("unavailable", movie.getWarningFetchStatus());
    assertNull(movie.getApiData().get("ratings"));
    assertFalse(movie.getWarningFetchMessage().isBlank());
  }

  /**
   * Scenario: Valid metadata but an HTTP 403 response for reports.
   *
   * <ul>
   *   <li>Given: valid metadata but an HTTP 403 response for reports.
   *   <li>When: selected details combine the independent endpoints.
   *   <li>Then: reports are marked unavailable rather than falsely shown as an empty safe list.
   * </ul>
   */
  @Test
  void reportAccessFailureDoesNotPretendThereAreNoWarnings() {
    ratingsStatus = 403;
    final Movie movie = gateway().getMovie("42");
    assertEquals("unavailable", movie.getWarningFetchStatus());
    assertTrue(movie.getApiData().containsKey("ratings"));
    assertNull(movie.getApiData().get("ratings"));
  }

  /**
   * Scenario: A response slower than the configured request timeout.
   *
   * <ul>
   *   <li>Given: a response slower than the configured request timeout.
   *   <li>When: movie search waits for the loopback provider.
   *   <li>Then: the bounded request produces an actionable timeout failure.
   * </ul>
   */
  @Test
  void slowResponsesTimeOut() {
    delayMillis = 250;
    final DoesTheDogDieMovieDataAccessObject api =
        new DoesTheDogDieMovieDataAccessObject(
            HttpClient.newHttpClient(), "test-key", base, Duration.ofMillis(30));
    assertTrue(
        assertThrows(MovieDataAccessException.class, () -> api.searchByTitle("Test"))
            .getMessage()
            .contains("timed out"));
  }

  /**
   * Scenario: A response exceeding the two-million-byte transport limit.
   *
   * <ul>
   *   <li>Given: a response exceeding the two-million-byte transport limit.
   *   <li>When: the HTTP body subscriber receives it.
   *   <li>Then: retrieval fails before oversized JSON can be parsed.
   * </ul>
   */
  @Test
  void responseSizeIsBoundedBeforeParsing() {
    search = "[\"" + "x".repeat(2_000_001) + "\"]";
    assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
  }

  /**
   * Scenario: An insecure endpoint, redirecting client, invalid timeout or embedded query.
   *
   * <ul>
   *   <li>Given: an insecure endpoint, redirecting client, invalid timeout or embedded query.
   *   <li>When: the movie adapter is constructed.
   *   <li>Then: unsafe transport configuration is rejected before HTTP access.
   * </ul>
   */
  @Test
  void unsafeEndpointAndRedirectConfigurationsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DoesTheDogDieMovieDataAccessObject(
                HttpClient.newHttpClient(),
                "test-key",
                URI.create("http://example.com/api/"),
                Duration.ofSeconds(1)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DoesTheDogDieMovieDataAccessObject(
                HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS).build(),
                "test-key",
                base,
                Duration.ofSeconds(1)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DoesTheDogDieMovieDataAccessObject(
                HttpClient.newHttpClient(), "test-key", base, Duration.ZERO));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DoesTheDogDieMovieDataAccessObject(
                HttpClient.newHttpClient(),
                "test-key",
                URI.create("https://example.com/api/?key=value"),
                Duration.ofSeconds(1)));
  }

  private DoesTheDogDieMovieDataAccessObject gateway() {
    return new DoesTheDogDieMovieDataAccessObject(
        HttpClient.newHttpClient(), "test-key", base, Duration.ofSeconds(2));
  }

  /**
   * Scenario: A credential containing prohibited whitespace, controls or non-ASCII text.
   *
   * <ul>
   *   <li>Given: a credential containing prohibited whitespace, controls or non-ASCII text.
   *   <li>When: the adapter validates the header credential.
   *   <li>Then: no request is sent and the failure never echoes the malformed value.
   * </ul>
   *
   * @param malformed invalid synthetic credential supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"bad\nkey", "bad\rkey", "bad key", "bad\tkey", "bad\u0000key", "badékey"})
  void malformedKeysFailBeforeHttpWithoutExposingTheirValues(String malformed) {
    final DoesTheDogDieMovieDataAccessObject api =
        new DoesTheDogDieMovieDataAccessObject(
            HttpClient.newHttpClient(), malformed, base, Duration.ofSeconds(2));
    final MovieDataAccessException failure =
        assertThrows(MovieDataAccessException.class, () -> api.searchByTitle("Minions"));
    assertTrue(failure.getMessage().contains("invalid characters"));
    assertFalse(failure.getMessage().contains(malformed));
    assertNull(failure.getCause());
    assertTrue(requests.isEmpty());
  }

  /**
   * Scenario: documented authentication JSON is returned with HTTP 401.
   *
   * <ul>
   *   <li>Given: missing or revoked key codes and a deliberately private server explanation.
   *   <li>When: search receives the provider's error/message envelope.
   *   <li>Then: the key setting is identified without exposing server text or treating it as a
   *       movie.
   * </ul>
   *
   * @param code provider authentication error code
   */
  @ParameterizedTest
  @ValueSource(strings = {"missing_api_key", "invalid_api_key"})
  void authenticationErrorEnvelopesDoNotExposeServerDescriptions(String code) {
    status = 401;
    search = new JSONObject().put("error", code).put("message", "private test-key").toString();
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
    assertTrue(error.getMessage().contains("DDD_API_KEY"));
    assertFalse(error.getMessage().contains("private"));
    assertFalse(error.getMessage().contains("test-key"));
    assertNull(error.getCause());
  }

  /**
   * Scenario: the provider rejects a higher-tier endpoint and a monthly quota separately.
   *
   * <ul>
   *   <li>Given: the documented upgrade_required and monthly_limit_exceeded responses.
   *   <li>When: each status and JSON code reaches the movie adapter.
   *   <li>Then: actionable explanations distinguish an upgrade from a short retryable limit.
   * </ul>
   */
  @Test
  void tierAndMonthlyQuotaErrorsHaveDifferentRecoveryExplanations() {
    status = 403;
    search = "{\"error\":\"upgrade_required\",\"message\":\"Upgrade\"}";
    assertTrue(
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"))
            .getMessage()
            .contains("higher API tier"));
    status = 429;
    retryAfter = "60";
    search = "{\"error\":\"monthly_limit_exceeded\",\"message\":\"Quota\"}";
    final String message =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"))
            .getMessage();
    assertTrue(message.contains("Monthly"));
    assertFalse(message.contains("Retry after"));
    assertEquals(2, requests.size());
  }

  /**
   * Scenario: a per-minute limit includes Retry-After, which may be absent or invalid.
   *
   * <ul>
   *   <li>Given: HTTP 429 and a valid numeric or untrusted retry-header value.
   *   <li>When: search translates the provider's JSON rate-limit failure.
   *   <li>Then: numeric advice is shown safely and no automatic retry makes another request.
   * </ul>
   *
   * @param value retry header supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"17", "-1", "not-a-delay", "test-key", "99999999999999999999"})
  void perMinuteLimitUsesOnlySafeRetryAdviceWithoutRetrying(String value) {
    status = 429;
    retryAfter = value;
    search = "{\"error\":\"rate_limit_exceeded\",\"message\":\"Slow down\"}";
    final String message =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"))
            .getMessage();
    assertTrue(message.contains("rate limit"));
    assertEquals("17".equals(value), message.contains("Retry after 17 seconds"));
    assertFalse(message.contains("test-key"));
    assertEquals(1, requests.size());
  }

  /**
   * Scenario: a proxy incorrectly delivers an API error envelope with HTTP 200.
   *
   * <ul>
   *   <li>Given: a documented code, unknown code, or malformed error field in successful HTTP.
   *   <li>When: the adapter receives an object instead of successful movie data.
   *   <li>Then: search fails safely without publishing the envelope or echoing its message.
   * </ul>
   *
   * @param envelope error response delivered with the deliberately inconsistent HTTP status
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"error\":\"invalid_api_key\",\"message\":\"private test-key\"}",
        "{\"message\":\"private test-key\",\"error\":\"monthly_limit_exceeded\"}",
        "{\"error\":\"unknown_code\",\"message\":\"private test-key\"}",
        "{\"error\":null,\"message\":\"private test-key\"}",
        "{\"error\":false,\"message\":\"private test-key\"}"
      })
  void errorEnvelopesNeverBecomeSuccessfulSearchResults(String envelope) {
    search = envelope;
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
    assertFalse(error.getMessage().contains("private"));
    assertFalse(error.getMessage().contains("test-key"));
    assertNull(error.getCause());
  }

  /**
   * Scenario: an authentication status conflicts with a JSON not-found code.
   *
   * <ul>
   *   <li>Given: HTTP 401 carrying an inconsistent not_found envelope.
   *   <li>When: search interprets the provider response.
   *   <li>Then: HTTP authentication failure takes precedence over an absent movie.
   * </ul>
   */
  @Test
  void httpFailureStatusTakesPrecedenceOverConflictingJsonCode() {
    status = 401;
    search = "{\"error\":\"not_found\",\"message\":\"Not found\"}";
    assertFalse(
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"))
            instanceof MovieNotFoundException);
  }

  /**
   * Scenario: required metadata succeeds but the optional report request cannot produce data.
   *
   * <ul>
   *   <li>Given: a report error envelope or an abruptly disconnected report connection.
   *   <li>When: selected details retrieve their optional reports.
   *   <li>Then: metadata stays usable and unknown reports are marked unavailable, never empty-safe.
   * </ul>
   */
  @Test
  void optionalReportEnvelopeAndIoFailurePreserveKnownMetadata() {
    ratings = "{\"error\":\"rate_limit_exceeded\",\"message\":\"Slow down\"}";
    assertEquals("unavailable", gateway().getMovie("42").getWarningFetchStatus());
    disconnectRatings = true;
    final Movie movie = gateway().getMovie("42");
    assertEquals("Test Movie", movie.getTitle());
    assertEquals("unavailable", movie.getWarningFetchStatus());
    assertNull(movie.getApiData().get("ratings"));
  }

  /**
   * Scenario: the server closes before a required request, producing a real IOException.
   *
   * <ul>
   *   <li>Given: a previously bound loopback server that is now stopped.
   *   <li>When: movie search tries to connect to its unavailable endpoint.
   *   <li>Then: a controlled transport failure retains IOException and is not misreported as no
   *       match.
   * </ul>
   */
  @Test
  void networkConnectionFailureRetainsItsIoCause() {
    server.stop(0);
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
    assertTrue(error.getCause() instanceof IOException);
    assertTrue(error.getMessage().contains("could not be reached"));
    assertFalse(error instanceof MovieNotFoundException);
  }

  /**
   * Scenario: an interrupted blocking request must not consume the caller's interrupt signal.
   *
   * <ul>
   *   <li>Given: the calling test thread is interrupted before sending a request.
   *   <li>When: the movie adapter translates the InterruptedException.
   *   <li>Then: the public failure is actionable and the interrupt flag remains set.
   * </ul>
   */
  @Test
  void interruptedRequestRestoresTheThreadInterruptFlag() {
    final DoesTheDogDieMovieDataAccessObject api = gateway();
    Thread.currentThread().interrupt();
    try {
      final MovieDataAccessException error =
          assertThrows(MovieDataAccessException.class, () -> api.searchByTitle("Test"));
      assertTrue(error.getCause() instanceof InterruptedException);
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }
}
