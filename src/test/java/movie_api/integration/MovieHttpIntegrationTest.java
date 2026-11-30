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
          final String body = isRatings ? ratings : path.equals("/api/v3/items") ? search : details;
          final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          try {
            if (delayMillis > 0) {
              Thread.sleep(delayMillis);
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", "/redirect-target");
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

  @ParameterizedTest
  @ValueSource(ints = {401, 403, 429, 500, 503, 302})
  void statusErrorsAreDistinctFromNotFoundAndNeverRedirect(int responseStatus) {
    status = responseStatus;
    final MovieDataAccessException failure =
        assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
    assertFalse(failure instanceof MovieNotFoundException);
    assertEquals(1, requests.size());
  }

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

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {" ", "0", "-1", "../42", "42?x=1", "42/ratings", "9223372036854775808", "1.2"})
  void invalidIdsAreRejectedBeforeHttp(String id) {
    assertThrows(MovieDataAccessException.class, () -> gateway().getMovie(id));
    assertTrue(requests.isEmpty());
  }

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

  @Test
  void mismatchedDetailIdentityAndWrongMediaAreNotPublished() {
    details = ITEM.replace("\"id\":42", "\"id\":43");
    assertThrows(MovieDataAccessException.class, () -> gateway().getMovie("42"));
    details = ITEM.replace("\"itemTypeId\":15", "\"itemTypeId\":14");
    assertThrows(MovieNotFoundException.class, () -> gateway().getMovie("42"));
  }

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

  @Test
  void reportAccessFailureDoesNotPretendThereAreNoWarnings() {
    ratingsStatus = 403;
    final Movie movie = gateway().getMovie("42");
    assertEquals("unavailable", movie.getWarningFetchStatus());
    assertTrue(movie.getApiData().containsKey("ratings"));
    assertNull(movie.getApiData().get("ratings"));
  }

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

  @Test
  void responseSizeIsBoundedBeforeParsing() {
    search = "[\"" + "x".repeat(2_000_001) + "\"]";
    assertThrows(MovieDataAccessException.class, () -> gateway().searchByTitle("Test"));
  }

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
}
