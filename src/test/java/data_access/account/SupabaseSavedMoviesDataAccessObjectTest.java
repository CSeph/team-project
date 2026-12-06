package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.supabase.SupabaseHttpClient;
import entity.movie.Movie;
import interface_adapter.movie_api.MovieSessionSource.Session;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Loopback integration and input-validation scenarios for the connected cloud movie backend.
 *
 * <p>SOLID: DIP supplies account/session boundaries independently of the real HTTP transport.
 * Pattern role: integration fixture exercising the Adapter without creating real Supabase users.
 */
@Tag("integration")
class SupabaseSavedMoviesDataAccessObjectTest {
  private static final UUID ALICE = UUID.fromString("11111111-1111-4111-8111-111111111111");
  private static final UUID BOB = UUID.fromString("22222222-2222-4222-8222-222222222222");
  private static final Instant NOW = Instant.parse("2030-01-01T00:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private final AtomicReference<String> localUsername = new AtomicReference<>("Alice");
  private final AtomicReference<Session> session = new AtomicReference<>(alice());
  private final List<Request> requests = new CopyOnWriteArrayList<>();
  private final Map<UUID, Map<String, JSONObject>> rows = new LinkedHashMap<>();
  private final AtomicInteger forcedStatus = new AtomicInteger();
  private final AtomicReference<String> forcedBody = new AtomicReference<>();
  private volatile Runnable duringRequest = () -> {};
  private HttpServer server;
  private SupabaseHttpClient http;

  @BeforeEach
  void startLoopbackStorage() throws Exception {
    rows.put(ALICE, Collections.synchronizedMap(new LinkedHashMap<>()));
    rows.put(BOB, Collections.synchronizedMap(new LinkedHashMap<>()));
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/rest/v1/movie_saved_items", this::handle);
    server.start();
    http =
        new SupabaseHttpClient(
            HttpClient.newHttpClient(),
            URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"),
            "sb_publishable_test_key");
  }

  @AfterEach
  void stopLoopbackStorage() {
    server.stop(0);
  }

  /**
   * Scenario: a reported username alone cannot authorize private cloud movie storage.
   *
   * <ul>
   *   <li>Input: the current local username and no Supabase authentication snapshot.
   *   <li>Action: read local session context and request each backend collection operation.
   *   <li>Output: local reporting works, all backend operations fail, and no HTTP is sent.
   * </ul>
   */
  @Test
  void localUsernameDoesNotFabricateSupabaseAuthentication() {
    session.set(null);
    assertEquals("Alice", store().getCurrentUsername());
    assertRejectedOperationsSendNoRequests();
    localUsername.set(null);
    assertNull(store().getCurrentUsername());
  }

  /**
   * Checks missing, expired, malformed, and mismatched authentication snapshots.
   *
   * <ul>
   *   <li>Input: Alice's account with one unusable authentication snapshot at a time.
   *   <li>Action: attempt load, save, and remove for Alice.
   *   <li>Output: every operation is rejected before HTTP, with no token in its error text.
   * </ul>
   */
  @Test
  void invalidAuthenticatedSnapshotsNeverSendStorageRequests() {
    for (Session invalid :
        Arrays.asList(
            null,
            new Session(null, ALICE, "private-test-token", NOW.plusSeconds(60)),
            new Session("Bob", BOB, "private-test-token", NOW.plusSeconds(60)),
            new Session("Alice", null, "private-test-token", NOW.plusSeconds(60)),
            new Session("Alice", new UUID(0, 0), "private-test-token", NOW.plusSeconds(60)),
            new Session("Alice", ALICE, null, NOW.plusSeconds(60)),
            new Session("Alice", ALICE, " ", NOW.plusSeconds(60)),
            new Session("Alice", ALICE, "private\ntest-token", NOW.plusSeconds(60)),
            new Session("Alice", ALICE, "private-test-token", null),
            new Session("Alice", ALICE, "private-test-token", NOW),
            new Session("Alice", ALICE, "private-test-token", NOW.minusSeconds(1)))) {
      session.set(invalid);
      assertRejectedOperationsSendNoRequests();
    }
  }

  /**
   * Checks a queued account action whose original local username is no longer active.
   *
   * <ul>
   *   <li>Input: Bob is active while the submitted request still names Alice.
   *   <li>Action: attempt Alice's load, save, and remove through the existing persistence port.
   *   <li>Output: no backend request is made for either account.
   * </ul>
   */
  @Test
  void changedLocalAccountRejectsTheOriginalAccountsQueuedOperations() {
    switchToBob();
    assertRejectedOperationsSendNoRequests();
  }

  /**
   * Checks native metadata round trips, nullable scores, upserts, and idempotent removals.
   *
   * <ul>
   *   <li>Input: authenticated Alice saves two snapshots while Bob owns the same first identity.
   *   <li>Action: upsert, reload, remove twice, and read Bob's collection separately.
   *   <li>Output: metadata survives; duplicate IDs remain unique per owner and Bob stays intact.
   * </ul>
   */
  @Test
  void savedMoviesRoundTripAndRemoveWithoutChangingAnotherAccountsCollection() {
    rows.get(BOB).put("42", row(BOB, movie("42", "Bob's movie", 6.0)));
    final SupabaseSavedMoviesDataAccessObject data = store();
    data.saveMovie("Alice", movie("42", "Titre, 用户 \"A\"\n", Double.NaN));
    data.saveMovie("Alice", movie("43", "Second", 7.5));
    data.saveMovie("Alice", movie("43", "Updated second", 8.5));
    final List<Movie> saved = data.getSavedMovies("Alice");
    assertEquals(2, saved.size());
    assertEquals("Titre, 用户 \"A\"\n", saved.get(0).getTitle());
    assertTrue(Double.isNaN(saved.get(0).getVoteAverage()));
    assertEquals("Updated second", saved.get(1).getTitle());
    assertEquals(8.5, saved.get(1).getVoteAverage());
    assertEquals("Description\nwith Unicode 用户", saved.get(0).getOverview());
    assertThrows(UnsupportedOperationException.class, () -> saved.add(movie("44", "X", 1)));
    data.removeMovie("Alice", "42");
    data.removeMovie("Alice", "42");
    assertEquals("43", data.getSavedMovies("Alice").get(0).getId());
    switchToBob();
    assertEquals("Bob's movie", data.getSavedMovies("Bob").get(0).getTitle());
    assertTrue(requests.stream().allMatch(request -> request.query.contains("user_id")));
  }

  /**
   * Checks that saving full selected details does not duplicate reports in account storage.
   *
   * <ul>
   *   <li>Input: a Movie carrying extra API fields and report data in its native metadata map.
   *   <li>Action: save that movie through the backend adapter.
   *   <li>Output: only minimal native metadata and the separate score are sent to PostgREST.
   * </ul>
   */
  @Test
  void saveSendsOnlyCompactNativeMetadataAndSeparateScore() {
    final Movie basic = movie("42", "Minions", 8);
    final Map<String, Object> expanded = new LinkedHashMap<>(basic.getApiData());
    expanded.put("ratings", List.of(Map.of("triggerDescription", "Very long report")));
    expanded.put("topicItemStats", List.of(Map.of("topicId", 1)));
    store()
        .saveMovie(
            "Alice",
            new Movie(
                basic.getId(),
                basic.getTitle(),
                basic.getReleaseYear(),
                basic.getPosterUrl(),
                basic.getGenres(),
                basic.getVoteAverage(),
                basic.getOverview(),
                expanded,
                List.of(),
                null));
    final Request sent = requests.get(0);
    final JSONObject body = new JSONObject(sent.body);
    assertEquals("POST", sent.method);
    assertEquals("on_conflict=user_id,movie_id", sent.query);
    assertEquals("resolution=merge-duplicates,return=minimal", sent.prefer);
    assertEquals("Bearer alice-test-token", sent.authorization);
    assertEquals(ALICE.toString(), body.getString("user_id"));
    assertEquals(42, body.getLong("movie_id"));
    assertEquals(8, body.getDouble("vote_average"));
    final JSONObject metadata = body.getJSONObject("metadata");
    assertEquals(6, metadata.length());
    assertEquals("Minions", metadata.getString("name"));
    assertEquals(2015, metadata.getInt("releaseYear"));
    assertFalse(metadata.has("ratings"));
    assertFalse(metadata.has("topicItemStats"));
    assertFalse(body.has("saved_at"));
  }

  /**
   * Scenario: missing optional metadata and valid rating boundaries must survive cloud persistence.
   *
   * <ul>
   *   <li>Input: authenticated Alice saves an unknown-year movie with no image or genres.
   *   <li>Action: upsert and reload unknown, zero, and maximum rating snapshots.
   *   <li>Output: optional fields remain unavailable, unknown scores stay unknown, and boundaries
   *       remain exact without fabricating a rating or release year.
   * </ul>
   */
  @Test
  void optionalMetadataAndBoundaryRatingsRoundTripWithoutInventedValues() {
    for (double score : new double[] {Double.NaN, 0, 10}) {
      store().saveMovie("Alice", new Movie("42", "Minimal movie", 0, null, null, score, null));
      final Movie saved = store().getSavedMovies("Alice").get(0);

      assertEquals(0, saved.getReleaseYear());
      assertNull(saved.getPosterUrl());
      assertNull(saved.getOverview());
      assertTrue(saved.getGenres().isEmpty());
      assertEquals(score, saved.getVoteAverage());
      assertEquals(1, rows.get(ALICE).size());
    }
  }

  /**
   * Reproduces a login change immediately after the authentication snapshot was captured.
   *
   * <ul>
   *   <li>Input: Alice submits Save while the session source returns her original snapshot.
   *   <li>Action: that source switches local and remote context to Bob before returning Alice.
   *   <li>Output: the request still uses Alice's captured token and UUID, never Bob's collection.
   * </ul>
   */
  @Test
  void accountSwitchDuringSnapshotCaptureNeverReplacesAlicesTokenWithBobs() {
    final AtomicInteger reads = new AtomicInteger();
    final SupabaseSavedMoviesDataAccessObject data =
        new SupabaseSavedMoviesDataAccessObject(
            http,
            localUsername::get,
            () -> {
              reads.incrementAndGet();
              final Session captured = session.get();
              switchToBob();
              return captured;
            },
            CLOCK);
    data.saveMovie("Alice", movie("42", "Alice's movie", 7));
    assertEquals(1, reads.get());
    assertEquals("Bearer alice-test-token", requests.get(0).authorization);
    assertEquals(ALICE.toString(), new JSONObject(requests.get(0).body).getString("user_id"));
    assertEquals(
        "Alice's movie", rows.get(ALICE).get("42").getJSONObject("metadata").getString("name"));
    assertTrue(rows.get(BOB).isEmpty());
  }

  /**
   * Reproduces an account change while a validated load is already traveling over HTTP.
   *
   * <ul>
   *   <li>Input: Alice owns a saved row and her load captures an authenticated snapshot.
   *   <li>Action: the loopback handler switches the application to Bob before responding.
   *   <li>Output: returned rows are checked against Alice, and Bob's token is never substituted.
   * </ul>
   */
  @Test
  void accountSwitchDuringReadKeepsTheOriginalOwnerAndToken() {
    rows.get(ALICE).put("42", row(ALICE, movie("42", "Alice's movie", 7)));
    duringRequest = this::switchToBob;
    final List<Movie> found = store().getSavedMovies("Alice");
    assertEquals("Alice's movie", found.get(0).getTitle());
    assertEquals("Bearer alice-test-token", requests.get(0).authorization);
    assertTrue(requests.get(0).query.contains("user_id=eq." + ALICE));
    assertEquals("Bob", localUsername.get());
  }

  /**
   * Reproduces an account change while a previously authorized remove is already in flight.
   *
   * <ul>
   *   <li>Input: Alice and Bob both saved the same provider identity.
   *   <li>Action: Bob becomes active during Alice's authenticated deletion request.
   *   <li>Output: only Alice's row is removed and Bob's saved copy survives.
   * </ul>
   */
  @Test
  void accountSwitchDuringRemoveCannotDeleteBobsMatchingMovie() {
    rows.get(ALICE).put("42", row(ALICE, movie("42", "Alice", 7)));
    rows.get(BOB).put("42", row(BOB, movie("42", "Bob", 8)));
    duringRequest = this::switchToBob;
    store().removeMovie("Alice", "42");
    assertTrue(rows.get(ALICE).isEmpty());
    assertEquals(1, rows.get(BOB).size());
    assertEquals("Bearer alice-test-token", requests.get(0).authorization);
  }

  /**
   * Checks rows whose ownership, identities, score, or native metadata are inconsistent.
   *
   * <ul>
   *   <li>Input: a successful HTTP response containing one malformed or cross-account row.
   *   <li>Action: retrieve Alice's saved collection.
   *   <li>Output: the entire result is rejected without exposing the response text or token.
   * </ul>
   */
  @Test
  void inconsistentRowsAreRejectedInsteadOfPublishingPartialOrForeignCollections() {
    final List<JSONObject> invalid = new ArrayList<>();
    invalid.add(row(BOB, movie("42", "Foreign", 8)));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("movie_id", 43));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("movie_id", 42.5));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("movie_id", "9223372036854775808"));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("metadata", new JSONArray()));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("vote_average", "private-test-token"));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("vote_average", -1));
    invalid.add(row(ALICE, movie("42", "X", 8)).put("vote_average", 11));
    final JSONObject wrongYear = row(ALICE, movie("42", "X", 8));
    wrongYear.getJSONObject("metadata").put("releaseYear", -1);
    invalid.add(wrongYear);
    final JSONObject fractionalYear = row(ALICE, movie("42", "X", 8));
    fractionalYear.getJSONObject("metadata").put("releaseYear", 2015.1);
    invalid.add(fractionalYear);
    final JSONObject blankName = row(ALICE, movie("42", "X", 8));
    blankName.getJSONObject("metadata").put("name", " ");
    invalid.add(blankName);
    for (JSONObject badRow : invalid) {
      forcedBody.set(new JSONArray().put(badRow).toString());
      final IllegalStateException failure =
          assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
      assertFalse(failure.getMessage().contains("private-test-token"));
      assertEquals("Supabase returned invalid saved movie data.", failure.getMessage());
    }
  }

  /**
   * Checks that duplicate provider identities cannot produce ambiguous saved cards.
   *
   * <ul>
   *   <li>Input: two rows for the same authenticated owner and provider identity.
   *   <li>Action: load the successful response.
   *   <li>Output: the duplicate collection is rejected instead of silently merging returned rows.
   * </ul>
   */
  @Test
  void duplicateReturnedMovieIdentitiesAreRejected() {
    final JSONObject row = row(ALICE, movie("42", "Minions", 8));
    forcedBody.set(new JSONArray().put(row).put(row).toString());
    assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
  }

  /**
   * Checks the upper collection boundary without silently truncating a larger backend result.
   *
   * <ul>
   *   <li>Input: exactly 500 valid rows followed by a response with the 501st sentinel row.
   *   <li>Action: load both responses through the same owner-filtered adapter.
   *   <li>Output: the supported collection loads, while the oversized response fails clearly.
   * </ul>
   */
  @Test
  void maximumCollectionLoadsAndOverflowSentinelPreventsSilentTruncation() {
    final JSONArray values = new JSONArray();
    for (int index = 1; index <= 500; index++) {
      values.put(row(ALICE, movie(Integer.toString(index), "Movie " + index, 8)));
    }
    forcedBody.set(values.toString());
    assertEquals(500, store().getSavedMovies("Alice").size());
    assertTrue(requests.get(0).query.contains("limit=501"));
    assertTrue(requests.get(0).query.contains("order=saved_at.asc,movie_id.asc"));
    values.put(row(ALICE, movie("501", "Overflow", 8)));
    forcedBody.set(values.toString());
    assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
  }

  /**
   * Checks invalid provider identities supplied to save and remove.
   *
   * <ul>
   *   <li>Input: an authenticated owner and a nonpositive, fractional, injected, or overflowing ID.
   *   <li>Action: attempt saving and removing that identity.
   *   <li>Output: both operations reject it before any HTTP request.
   * </ul>
   *
   * @param id invalid provider identity supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "01", "42.5", "42&user_id=eq.other", "9223372036854775808"})
  void invalidMovieIdentitiesNeverReachBackendStorage(String id) {
    assertThrows(
        IllegalArgumentException.class, () -> store().saveMovie("Alice", movie(id, "X", 8)));
    assertThrows(IllegalArgumentException.class, () -> store().removeMovie("Alice", id));
    assertTrue(requests.isEmpty());
  }

  /**
   * Checks invalid snapshots whose ID is valid but whose saved metadata is unusable.
   *
   * <ul>
   *   <li>Input: a missing movie, negative year, infinite score, or score outside zero to ten.
   *   <li>Action: attempt saving each snapshot for a valid authenticated owner.
   *   <li>Output: all invalid inputs fail without contacting storage.
   * </ul>
   */
  @Test
  void invalidMovieSnapshotsNeverSendPartialWrites() {
    assertThrows(IllegalArgumentException.class, () -> store().saveMovie("Alice", null));
    for (Movie invalid :
        List.of(
            new Movie("42", "X", -1, null, List.of(), 8, null),
            movie("42", "X", Double.POSITIVE_INFINITY),
            movie("42", "X", -0.1),
            movie("42", "X", 10.1))) {
      assertThrows(IllegalArgumentException.class, () -> store().saveMovie("Alice", invalid));
    }
    assertTrue(requests.isEmpty());
  }

  /**
   * Checks unsuccessful PostgREST statuses without revealing their response bodies.
   *
   * <ul>
   *   <li>Input: an error status and a deliberately sensitive-looking backend message.
   *   <li>Action: attempt each saved-movie operation.
   *   <li>Output: safe status failures reach the caller; backend messages and tokens remain hidden.
   * </ul>
   *
   * @param status unsuccessful HTTP status supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(ints = {302, 400, 401, 403, 404, 408, 409, 422, 429, 500, 502, 503, 504})
  void backendFailureStatusesDoNotLeakResponseBodies(int status) {
    forcedStatus.set(status);
    forcedBody.set("{\"message\":\"private-test-token and database detail\"}");
    for (Runnable operation :
        List.<Runnable>of(
            () -> store().getSavedMovies("Alice"),
            () -> store().saveMovie("Alice", movie("42", "Minions", 8)),
            () -> store().removeMovie("Alice", "42"))) {
      final IllegalStateException failure =
          assertThrows(IllegalStateException.class, operation::run);
      assertTrue(failure.getMessage().contains(Integer.toString(status)));
      assertFalse(failure.getMessage().contains("private-test-token"));
      assertFalse(failure.getMessage().contains("database detail"));
    }
  }

  /**
   * Checks malformed successful bodies that are not a saved-row array.
   *
   * <ul>
   *   <li>Input: invalid JSON, an error object, or an array with an invalid row shape.
   *   <li>Action: load saved movies after a nominally successful status.
   *   <li>Output: a safe parsing failure replaces the entire untrusted response.
   * </ul>
   *
   * @param body invalid success body supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"private-test-token", "{}", "[null]", "[{}]"})
  void malformedSuccessResponsesAreControlledStorageFailures(String body) {
    forcedBody.set(body);
    final IllegalStateException failure =
        assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
    assertEquals("Supabase returned invalid saved movie data.", failure.getMessage());
    assertFalse(failure.getMessage().contains("private-test-token"));
  }

  /**
   * Checks a real unavailable connection rather than an artificial HTTP error response.
   *
   * <ul>
   *   <li>Input: the loopback server is stopped after transport construction.
   *   <li>Action: attempt retrieving the saved collection.
   *   <li>Output: an IOException becomes a safe unavailable-storage failure.
   * </ul>
   */
  @Test
  void unavailableConnectionBecomesSafeStorageFailure() {
    server.stop(0);
    final IllegalStateException failure =
        assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
    assertEquals("Supabase saved movie storage could not be reached.", failure.getMessage());
  }

  /**
   * Checks that an interrupted caller keeps its cancellation signal after storage translation.
   *
   * <ul>
   *   <li>Input: the test thread is interrupted before a backend request.
   *   <li>Action: load saved movies and translate the interrupted transport call.
   *   <li>Output: a controlled failure is returned while the thread's interrupt flag remains set.
   * </ul>
   */
  @Test
  void interruptedStorageRequestPreservesTheCancellationSignal() {
    Thread.currentThread().interrupt();
    try {
      final IllegalStateException failure =
          assertThrows(IllegalStateException.class, () -> store().getSavedMovies("Alice"));
      assertTrue(failure.getMessage().contains("interrupted"));
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  private void assertRejectedOperationsSendNoRequests() {
    for (Runnable operation :
        List.<Runnable>of(
            () -> store().getSavedMovies("Alice"),
            () -> store().saveMovie("Alice", movie("42", "Minions", 8)),
            () -> store().removeMovie("Alice", "42"))) {
      final IllegalStateException failure =
          assertThrows(IllegalStateException.class, operation::run);
      assertFalse(failure.getMessage().contains("private-test-token"));
    }
    assertTrue(requests.isEmpty());
  }

  private SupabaseSavedMoviesDataAccessObject store() {
    return new SupabaseSavedMoviesDataAccessObject(http, localUsername::get, session::get, CLOCK);
  }

  private static Session alice() {
    return new Session("Alice", ALICE, "alice-test-token", NOW.plusSeconds(60));
  }

  private void switchToBob() {
    localUsername.set("Bob");
    session.set(new Session("Bob", BOB, "bob-test-token", NOW.plusSeconds(60)));
  }

  private static Movie movie(String id, String title, double score) {
    return new Movie(
        id,
        title,
        2015,
        "https://example.test/poster.png",
        List.of("Animation", "Comedy"),
        score,
        "Description\nwith Unicode 用户");
  }

  private static JSONObject row(UUID owner, Movie movie) {
    return new JSONObject()
        .put("user_id", owner.toString())
        .put("movie_id", Long.parseLong(movie.getId()))
        .put("metadata", new JSONObject(movie.getApiData()))
        .put(
            "vote_average",
            Double.isNaN(movie.getVoteAverage()) ? JSONObject.NULL : movie.getVoteAverage());
  }

  private void handle(HttpExchange exchange) throws IOException {
    final String method = exchange.getRequestMethod();
    final String query = exchange.getRequestURI().getRawQuery();
    final String body =
        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    final String authorization = exchange.getRequestHeaders().getFirst("Authorization");
    requests.add(
        new Request(
            method, query, body, authorization, exchange.getRequestHeaders().getFirst("Prefer")));
    duringRequest.run();
    if (forcedStatus.get() != 0 || forcedBody.get() != null) {
      respond(exchange, forcedStatus.get() == 0 ? 200 : forcedStatus.get(), forcedBody.get());
      return;
    }
    final UUID owner;
    if ("Bearer alice-test-token".equals(authorization)) {
      owner = ALICE;
    } else if ("Bearer bob-test-token".equals(authorization)) {
      owner = BOB;
    } else {
      respond(exchange, 401, "{}");
      return;
    }
    if ("POST".equals(method)) {
      final JSONObject value = new JSONObject(body);
      if (!owner.toString().equals(value.getString("user_id"))) {
        respond(exchange, 403, "{}");
        return;
      }
      rows.get(owner).put(value.get("movie_id").toString(), value);
      respond(exchange, 201, "");
    } else if (!query.contains("user_id=eq." + owner)) {
      respond(exchange, 403, "{}");
    } else if ("GET".equals(method)) {
      respond(exchange, 200, new JSONArray(rows.get(owner).values()).toString());
    } else {
      final String id = query.substring(query.indexOf("movie_id=eq.") + "movie_id=eq.".length());
      rows.get(owner).remove(id);
      respond(exchange, 204, null);
    }
  }

  private static void respond(HttpExchange exchange, int status, String body) throws IOException {
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    if (status == 204) {
      exchange.sendResponseHeaders(status, -1);
    } else {
      final byte[] bytes = (body == null ? "" : body).getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status, bytes.length);
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }

  private static final class Request {
    private final String method;
    private final String query;
    private final String body;
    private final String authorization;
    private final String prefer;

    private Request(String method, String query, String body, String authorization, String prefer) {
      this.method = method;
      this.query = query;
      this.body = body;
      this.authorization = authorization;
      this.prefer = prefer;
    }
  }
}
