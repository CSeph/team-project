package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import com.sun.net.httpserver.HttpServer;
import data_access.movie.SupabaseMovieDataAccessObject;
import entity.movie.Movie;
import interface_adapter.movie_api.MovieJsonOutput;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/** Loopback end-to-end coverage of proxy transport, native mapping, use cases, and JSON outputs. */
class SupabaseMovieProxyIntegrationTest {
  private static final String ITEM =
      "{\"id\":42,\"name\":\"Test Movie\",\"itemTypeId\":15,"
          + "\"releaseYear\":2020,\"genres\":[\"Mystery\"],\"overview\":\"A description\","
          + "\"posterImage\":null,\"futureNativeField\":{\"value\":7},\"topicItemStats\":[]}";
  private HttpServer server;
  private ExecutorService executor;
  private URI project;
  private volatile String search = "[" + ITEM + "]";
  private volatile String details = ITEM;
  private volatile String ratings = "[]";
  private volatile int status = 200;
  private volatile int ratingsStatus = 200;
  private volatile String retryAfter;
  private volatile String gatewayError;
  private volatile long delayMillis;
  private volatile boolean disconnectRatings;
  private final List<URI> requests = new CopyOnWriteArrayList<>();
  private final AtomicReference<Map<String, String>> parameters = new AtomicReference<>();
  private final AtomicReference<String> key = new AtomicReference<>();
  private final AtomicReference<String> bearer = new AtomicReference<>();

  @BeforeEach
  void start() throws IOException {
    executor = Executors.newCachedThreadPool();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.setExecutor(executor);
    server.createContext(
        "/functions/v1/",
        exchange -> {
          requests.add(exchange.getRequestURI());
          final Map<String, String> query = new HashMap<>();
          for (String pair : exchange.getRequestURI().getRawQuery().split("&")) {
            final String[] parts = pair.split("=", 2);
            query.put(parts[0], URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
          }
          parameters.set(query);
          key.set(exchange.getRequestHeaders().getFirst("apikey"));
          bearer.set(exchange.getRequestHeaders().getFirst("Authorization"));
          final boolean reports = "ratings".equals(query.get("action"));
          if (reports && disconnectRatings) {
            exchange.close();
            return;
          }
          try {
            if (delayMillis > 0) {
              Thread.sleep(delayMillis);
            }
            if (retryAfter != null) {
              exchange.getResponseHeaders().set("Retry-After", retryAfter);
            }
            if (gatewayError != null) {
              exchange.getResponseHeaders().set("sb-error-code", gatewayError);
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", "/redirect-target");
            final String value =
                reports ? ratings : "search".equals(query.get("action")) ? search : details;
            final byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(reports ? ratingsStatus : status, bytes.length);
            exchange.getResponseBody().write(bytes);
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
   * Checks guest search with Unicode and query delimiters.
   *
   * <ul>
   *   <li>Input: a padded title with Unicode and ampersands plus mixed media results.
   *   <li>Action: search through the default public Edge Function.
   *   <li>Output: the query is encoded, only movies return, and headers carry the public project
   *       key rather than a DTDD credential or signed-in user's token.
   * </ul>
   */
  @Test
  void guestSearchEncodesTitlesAndFiltersOtherMedia() {
    search = "[" + ITEM + ",{\"id\":7,\"name\":\"A Book\",\"itemTypeId\":14}]";
    final SupabaseMovieDataAccessObject movies = movies();
    assertEquals(1, movies.searchByTitle("  Café & 用户 ?  ").size());
    assertEquals("search", parameters.get().get("action"));
    assertEquals("Café & 用户 ?", parameters.get().get("query"));
    assertEquals("/functions/v1/movie-api", requests.get(0).getPath());
    assertEquals("sb_publishable_test-only", key.get());
    assertEquals("Bearer sb_publishable_test-only", bearer.get());
    assertFalse(requests.get(0).toString().contains("sb_publishable"));
    assertEquals(List.of("Mystery"), movies.getAvailableGenres());
  }

  /**
   * Checks both teammate JSON outputs using the unchanged use cases.
   *
   * <ul>
   *   <li>Input: native metadata with explicit nulls, nested future fields, and a known report.
   *   <li>Action: invoke search and details through MovieApiFactory.jsonOutput.
   *   <li>Output: native names, nested values, and ratings survive all three proxy requests.
   * </ul>
   */
  @Test
  void nativeJsonOutputsRemainCompatibleAcrossBothUseCases() {
    ratings = "[{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1,\"cueDescription\":\"A cue\"}]";
    final SupabaseMovieDataAccessObject movies = movies();
    final MovieJsonOutput json = new MovieApiFactory(movies, movies).jsonOutput();
    final JSONObject item = json.search("Test").getJSONArray("items").getJSONObject(0);
    assertEquals("Test Movie", item.getString("name"));
    assertTrue(item.isNull("posterImage"));
    assertEquals(7, item.getJSONObject("futureNativeField").getInt("value"));
    final JSONObject selected = json.details("42");
    assertEquals(
        "A cue", selected.getJSONArray("ratings").getJSONObject(0).getString("cueDescription"));
    assertEquals("ratings", parameters.get().get("action"));
    assertEquals("42", parameters.get().get("id"));
    assertEquals(3, requests.size());
  }

  /**
   * Checks title validation before any network access.
   *
   * <ul>
   *   <li>Input: a null/blank or overlong title, followed by exactly 200 characters.
   *   <li>Action: search with each invalid value and then the valid boundary.
   *   <li>Output: invalid titles make no requests and the boundary title remains usable.
   * </ul>
   */
  @Test
  void invalidQueriesDoNotReachTheProxyAndTheLengthBoundaryWorks() {
    final SupabaseMovieDataAccessObject movies = movies();
    for (String query : new String[] {null, "", " \t", "x".repeat(201)}) {
      assertThrows(MovieDataAccessException.class, () -> movies.searchByTitle(query));
    }
    assertTrue(requests.isEmpty());
    assertEquals(1, movies.searchByTitle("x".repeat(200)).size());
  }

  /**
   * Checks invalid provider identities without calling the function.
   *
   * <ul>
   *   <li>Input: missing, negative, overflowing, whitespace, or path-like selected IDs.
   *   <li>Action: request selected metadata.
   *   <li>Output: validation fails before any HTTP call.
   * </ul>
   *
   * @param id invalid selected identity supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        " ",
        "-1",
        "0",
        "1/ratings",
        "../42",
        "9223372036854775808",
        "99999999999999999999"
      })
  void invalidMovieIdentitiesFailBeforeHttp(String id) {
    assertThrows(MovieDataAccessException.class, () -> movies().getMovie(id));
    assertTrue(requests.isEmpty());
  }

  /**
   * Checks malformed native search results and duplicate movie identities.
   *
   * <ul>
   *   <li>Input: invalid JSON, wrong item types, malformed fields, or repeated native items.
   *   <li>Action: search through the proxy adapter.
   *   <li>Output: no invalid results or partial genre-cache changes are published.
   * </ul>
   *
   * @param body malformed native search fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "not JSON",
        "{}",
        "[1]",
        "[{\"id\":42,\"name\":null,\"itemTypeId\":15}]",
        "[{\"id\":42,\"name\":\"A\",\"itemTypeId\":15,\"genres\":4}]",
        "duplicate"
      })
  void malformedSearchResultsDoNotPublishPartialState(String body) {
    search = "duplicate".equals(body) ? "[" + ITEM + "," + ITEM + "]" : body;
    final SupabaseMovieDataAccessObject movies = movies();
    assertThrows(MovieDataAccessException.class, () -> movies.searchByTitle("Test"));
    assertTrue(movies.getAvailableGenres().isEmpty());
  }

  /**
   * Checks an absent movie independently from transport failures.
   *
   * <ul>
   *   <li>Input: an empty array, books only, or an upstream HTTP 404/not_found envelope.
   *   <li>Action: search each legitimate missing-movie response.
   *   <li>Output: each produces the established movienotfound exception.
   * </ul>
   */
  @Test
  void emptySearchAndUpstreamNotFoundRetainTheAgreedFailureType() {
    search = "[]";
    assertThrows(MovieNotFoundException.class, () -> movies().searchByTitle("Test"));
    search = "[{\"id\":7,\"name\":\"A Book\",\"itemTypeId\":14}]";
    assertThrows(MovieNotFoundException.class, () -> movies().searchByTitle("Test"));
    status = 404;
    search = "{\"error\":\"not_found\",\"message\":\"No movie\"}";
    assertThrows(MovieNotFoundException.class, () -> movies().searchByTitle("Test"));
  }

  /**
   * Checks a missing Supabase function separately from a missing provider movie.
   *
   * <ul>
   *   <li>Input: gateway HTTP 404 with known deployment codes or sb-error-code.
   *   <li>Action: search through a missing/misnamed function.
   *   <li>Output: deployment failure is actionable and never claims the movie was not found.
   * </ul>
   *
   * @param code gateway deployment marker supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"NOT_FOUND", "NOT_FOUND_FUNCTION_BLOB", "header"})
  void missingFunctionIsNotMistakenForAnAbsentMovie(String code) {
    status = 404;
    gatewayError = "header".equals(code) ? "missing-function" : null;
    search = new JSONObject().put("code", code).put("message", "private server text").toString();
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"));
    assertFalse(error instanceof MovieNotFoundException);
    assertTrue(error.getMessage().contains("deployment"));
    assertFalse(error.getMessage().contains("private"));
  }

  /**
   * Checks Supabase authentication, unavailable services, and redirects.
   *
   * <ul>
   *   <li>Input: a non-success HTTP response without an upstream provider error code.
   *   <li>Action: search once through the proxy.
   *   <li>Output: a safe service failure is distinct from not-found and no redirect is followed.
   * </ul>
   *
   * @param responseStatus non-success gateway or server status
   */
  @ParameterizedTest
  @ValueSource(ints = {401, 403, 429, 500, 502, 503, 302})
  void gatewayAndServerFailuresNeverBecomeMissingMovieResults(int responseStatus) {
    status = responseStatus;
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"));
    assertFalse(error instanceof MovieNotFoundException);
    if (status == 401 || status == 403) {
      assertTrue(error.getMessage().contains("Supabase"));
    }
    assertEquals(1, requests.size());
  }

  /**
   * Checks provider-specific credential, tier, and quota responses forwarded by the function.
   *
   * <ul>
   *   <li>Input: a documented provider error code/status and deliberately private server text.
   *   <li>Action: translate the envelope through the proxy adapter.
   *   <li>Output: advice identifies the upstream problem without exposing provider or client keys.
   * </ul>
   *
   * @param responseStatus upstream HTTP status
   * @param code documented provider failure code
   * @param explanation expected safe recovery wording
   */
  @ParameterizedTest
  @CsvSource({
    "401,missing_api_key,server",
    "401,invalid_api_key,server",
    "403,upgrade_required,tier",
    "429,monthly_limit_exceeded,monthly",
    "429,rate_limit_exceeded,rate limit"
  })
  void providerFailuresRemainDistinctFromGatewayCredentials(
      int responseStatus, String code, String explanation) {
    status = responseStatus;
    search =
        new JSONObject().put("error", code).put("message", "private provider-test-key").toString();
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"));
    assertTrue(error.getMessage().contains(explanation));
    assertFalse(error.getMessage().contains("private"));
    assertFalse(error.getMessage().contains("provider-test-key"));
    assertNull(error.getCause());
  }

  /**
   * Checks bounded, nonautomatic recovery advice for rate limits.
   *
   * <ul>
   *   <li>Input: HTTP 429 with absent, numeric, invalid, or secret-like Retry-After text.
   *   <li>Action: search once without automatic retries.
   *   <li>Output: only safe numeric delay advice appears and server text is never echoed.
   * </ul>
   *
   * @param retry untrusted retry header supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"17", "-1", "private-test-token", "99999999999999999"})
  void rateLimitAdviceAcceptsOnlySafeNumericHeaders(String retry) {
    status = 429;
    retryAfter = retry;
    search = "{\"error\":\"rate_limit_exceeded\"}";
    final String message =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"))
            .getMessage();
    assertEquals("17".equals(retry), message.contains("Retry after 17 seconds"));
    assertFalse(message.contains("private-test-token"));
    assertEquals(1, requests.size());
  }

  /**
   * Checks error envelopes delivered incorrectly with successful HTTP.
   *
   * <ul>
   *   <li>Input: known, unknown, null, boolean, or malformed error fields with private message
   *       text.
   *   <li>Action: search through the native response decoder.
   *   <li>Output: no envelope becomes a movie and no parser cause exposes the response text.
   * </ul>
   *
   * @param envelope successful-HTTP error response supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"error\":\"invalid_api_key\",\"message\":\"private-test-token\"}",
        "{\"error\":\"unknown\",\"message\":\"private-test-token\"}",
        "{\"error\":null,\"message\":\"private-test-token\"}",
        "{\"error\":false,\"message\":\"private-test-token\"}",
        "{\"private-test-token\":1,\"private-test-token\":2}"
      })
  void successfulHttpErrorEnvelopesAreRejectedWithoutDisclosure(String envelope) {
    search = envelope;
    final MovieDataAccessException error =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"));
    assertFalse(error.getMessage().contains("private-test-token"));
    assertNull(error.getCause());
  }

  /**
   * Checks metadata that does not identify the selected movie.
   *
   * <ul>
   *   <li>Input: details with a different ID, nonmovie category, or malformed required metadata.
   *   <li>Action: retrieve the selected movie.
   *   <li>Output: incorrect metadata is rejected before a ratings request or presentation.
   * </ul>
   */
  @Test
  void selectedMetadataMustMatchTheRequestedIdentityAndMediaType() {
    details = ITEM.replace("\"id\":42", "\"id\":43");
    assertThrows(MovieDataAccessException.class, () -> movies().getMovie("42"));
    details = ITEM.replace("\"itemTypeId\":15", "\"itemTypeId\":14");
    assertThrows(MovieNotFoundException.class, () -> movies().getMovie("42"));
    details = ITEM.replace("\"name\":\"Test Movie\"", "\"name\":null");
    assertThrows(MovieDataAccessException.class, () -> movies().getMovie("42"));
    assertEquals(3, requests.size());
  }

  /**
   * Checks invalid optional reports without losing validated metadata.
   *
   * <ul>
   *   <li>Input: malformed report JSON, foreign item IDs, duplicate reports, or a provider
   *       envelope.
   *   <li>Action: retrieve metadata followed by community ratings.
   *   <li>Output: metadata remains usable while reports are unavailable and native ratings is null.
   * </ul>
   *
   * @param reportBody invalid report response supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "invalid JSON",
        "[1]",
        "[{\"id\":1,\"itemId\":99,\"topicId\":153,\"yes\":1}]",
        "[{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1},"
            + "{\"id\":1,\"itemId\":42,\"topicId\":153,\"yes\":1}]",
        "{\"error\":\"rate_limit_exceeded\"}"
      })
  void malformedAndUnavailableReportsPreserveKnownMetadata(String reportBody) {
    ratings = reportBody;
    final Movie movie = movies().getMovie("42");
    assertEquals("Test Movie", movie.getTitle());
    assertEquals("unavailable", movie.getWarningFetchStatus());
    assertNull(movie.getApiData().get("ratings"));
    assertFalse(movie.getWarningFetchMessage().isBlank());
  }

  /**
   * Checks successful empty reports separately from inaccessible or disconnected reports.
   *
   * <ul>
   *   <li>Input: empty successful ratings, HTTP 403, then an abruptly closed rating connection.
   *   <li>Action: retrieve selected details for each independent endpoint outcome.
   *   <li>Output: only successful empty ratings count as available; metadata survives both
   *       failures.
   * </ul>
   */
  @Test
  void emptyReportsDifferFromAccessAndIoFailures() {
    assertEquals("available", movies().getMovie("42").getWarningFetchStatus());
    ratingsStatus = 403;
    assertEquals("unavailable", movies().getMovie("42").getWarningFetchStatus());
    disconnectRatings = true;
    final Movie movie = movies().getMovie("42");
    assertEquals("Test Movie", movie.getTitle());
    assertEquals("unavailable", movie.getWarningFetchStatus());
  }

  /**
   * Checks proxy timeout and unreachable-endpoint failure translation.
   *
   * <ul>
   *   <li>Input: a delayed loopback response followed by a stopped server.
   *   <li>Action: search through a short-timeout adapter and then the normal adapter.
   *   <li>Output: controlled service explanations retain IO causes and never report no matching
   *       movie.
   * </ul>
   */
  @Test
  void transportTimeoutAndConnectionFailuresHaveSafeExplanations() {
    delayMillis = 250;
    final SupabaseMovieDataAccessObject shortTimeout =
        new SupabaseMovieDataAccessObject(
            new SupabaseHttpClient(
                HttpClient.newHttpClient(),
                project,
                "sb_publishable_test-only",
                Duration.ofMillis(30)));
    final MovieDataAccessException timeout =
        assertThrows(MovieDataAccessException.class, () -> shortTimeout.searchByTitle("Test"));
    assertTrue(timeout.getMessage().contains("timed out"));
    assertTrue(timeout.getCause() instanceof IOException);
    server.stop(0);
    final MovieDataAccessException failure =
        assertThrows(MovieDataAccessException.class, () -> movies().searchByTitle("Test"));
    assertTrue(failure.getMessage().contains("could not be reached"));
    assertTrue(failure.getCause() instanceof IOException);
    assertFalse(failure instanceof MovieNotFoundException);
  }

  /**
   * Checks cancellation propagation through the movie application boundary.
   *
   * <ul>
   *   <li>Input: an interrupted caller and valid proxy configuration.
   *   <li>Action: search and then clear the test's interrupt flag in finally.
   *   <li>Output: the service failure retains InterruptedException and the caller flag stays set.
   * </ul>
   */
  @Test
  void interruptedMovieRequestsPreserveCancellation() {
    final SupabaseMovieDataAccessObject movies = movies();
    Thread.currentThread().interrupt();
    try {
      final MovieDataAccessException failure =
          assertThrows(MovieDataAccessException.class, () -> movies.searchByTitle("Test"));
      assertTrue(failure.getCause() instanceof InterruptedException);
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  /**
   * Checks function-name validation before it can affect a request path.
   *
   * <ul>
   *   <li>Input: missing, blank, external, or path-like function names.
   *   <li>Action: construct a movie adapter from otherwise valid public configuration.
   *   <li>Output: unsafe names fail without sending any request.
   * </ul>
   *
   * @param function invalid function path segment supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        " ",
        "../movie-api",
        "https://example.com",
        "movie/api",
        "movie-api?query=x",
        "bad\nname"
      })
  void unsafeFunctionNamesAreRejectedBeforeHttp(String function) {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new SupabaseMovieDataAccessObject(
                new SupabaseHttpClient(
                    HttpClient.newHttpClient(), project, "sb_publishable_test-only"),
                function));
    assertTrue(requests.isEmpty());
  }

  private SupabaseMovieDataAccessObject movies() {
    return new SupabaseMovieDataAccessObject(
        new SupabaseHttpClient(HttpClient.newHttpClient(), project, "sb_publishable_test-only"));
  }
}
