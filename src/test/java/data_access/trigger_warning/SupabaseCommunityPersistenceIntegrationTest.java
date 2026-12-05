package data_access.trigger_warning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Verifies community persistence against an isolated Supabase HTTP contract.
 *
 * <ul>
 *   <li>Input: synthetic owners, records, tokens, and loopback PostgREST responses.
 *   <li>Action: calls the production community adapter through its existing storage ports.
 *   <li>Output: assertions identify confirmed writes, safe failures, and account isolation.
 * </ul>
 *
 * <p>SOLID: DIP substitutes the external service. Pattern: integration fixture around an Adapter.
 */
class SupabaseCommunityPersistenceIntegrationTest {
  private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
  private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
  private static final String WARNING = "10000000-0000-0000-0000-000000000001";
  private HttpServer server;
  private URI project;
  private int status = 201;
  private String response = "";
  private boolean paged;
  private final AtomicInteger requests = new AtomicInteger();
  private String requestPath;
  private String requestBody;
  private String authorization;
  private String preference;
  private SupabaseCommunityWarningDataAccessObject data;

  /** Starts a loopback endpoint and constructs the production adapter without real credentials. */
  @BeforeEach
  void startFixture() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/rest/v1/", this::respond);
    server.start();
    project = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    data = adapter(() -> "alice-fixture-token");
  }

  /** Releases the loopback endpoint after each isolated persistence scenario. */
  @AfterEach
  void stopFixture() {
    server.stop(0);
  }

  /**
   * Covers a confirmed warning insert with nullable timing and native database field names.
   *
   * <ul>
   *   <li>Input: a loaded movie ID, Alice's UUID, and a whole-movie warning.
   *   <li>Action: saves through the existing warning storage port.
   *   <li>Output: PostgREST receives native fields and Alice's token; Auth supplies author_id.
   * </ul>
   */
  @Test
  void warningInsertUsesTheCapturedOwnerAndNativeFields() {
    data.saveWarning(warning(null, null));
    final JSONObject sent = new JSONObject(requestBody);
    assertEquals("/rest/v1/community_trigger_warnings", requestPath);
    assertEquals("Bearer alice-fixture-token", authorization);
    assertEquals("return=minimal,missing=default", preference);
    assertEquals(WARNING, sent.getString("id"));
    assertEquals("42", sent.getString("media_id"));
    assertEquals("violence", sent.getString("category_name"));
    assertEquals("HIGH", sent.getString("severity"));
    assertFalse(sent.has("author_id"));
    assertFalse(sent.has("start_seconds"));
    assertFalse(sent.has("end_seconds"));
  }

  /**
   * Covers timed warning fields and Unicode description text surviving the HTTP boundary.
   *
   * <ul>
   *   <li>Input: a warning from twelve to twenty seconds with a non-ASCII description.
   *   <li>Action: writes its immutable entity through the adapter.
   *   <li>Output: the request contains the exact times and description, without a CSV write.
   * </ul>
   */
  @Test
  void timedWarningPreservesItsTimesAndDescription() {
    data.saveWarning(warning(12, 20));
    final JSONObject sent = new JSONObject(requestBody);
    assertEquals(12, sent.getInt("start_seconds"));
    assertEquals(20, sent.getInt("end_seconds"));
    assertEquals("Flashing lights — 警告", sent.getString("description"));
  }

  /**
   * Covers authenticated reading of another author's shared community warning.
   *
   * <ul>
   *   <li>Input: a valid joined warning/category response with null timing fields.
   *   <li>Action: requests warnings for one movie through its existing query port.
   *   <li>Output: the shared record is mapped with encoded filtering and an immutable result list.
   * </ul>
   */
  @Test
  void warningReadMapsTheJoinedCategoryAndNullableTiming() {
    status = 200;
    response = new JSONArray().put(warningRow()).toString();
    final List<TriggerWarning> warnings = data.findWarningsByMediaId("movie / 42");
    assertEquals(1, warnings.size());
    assertEquals(BOB.toString(), warnings.get(0).getAuthorId());
    assertEquals(SeverityThreshold.HIGH, warnings.get(0).getSeverity());
    assertEquals(null, warnings.get(0).getStartSeconds());
    assertTrue(requestPath.contains("media_id=eq.movie%20%2F%2042"));
    assertThrows(UnsupportedOperationException.class, warnings::clear);
    assertEquals(1, requests.get());
  }

  /**
   * Covers a collection spanning a full page followed by a short final page.
   *
   * <ul>
   *   <li>Input: one hundred category records and one additional final record.
   *   <li>Action: reads through PostgREST offset pagination.
   *   <li>Output: all 101 records return after two requests, without requesting a redundant page.
   * </ul>
   */
  @Test
  void categoryPaginationStopsAfterTheShortFinalPage() {
    status = 200;
    paged = true;
    assertEquals(101, data.listCategories().size());
    assertEquals(2, requests.get());
    assertTrue(requestPath.endsWith("offset=100"));
  }

  /**
   * Covers duplicate categories and comments whose target warning has been removed.
   *
   * <ul>
   *   <li>Input: documented PostgREST uniqueness and foreign-key conflict responses.
   *   <li>Action: inserts a category and then a comment through their existing ports.
   *   <li>Output: each expected conflict returns false rather than falsely reporting success.
   * </ul>
   */
  @Test
  void expectedCategoryAndCommentConflictsReturnFalse() {
    status = 409;
    response = "{\"code\":\"23505\"}";
    assertFalse(data.addCategoryIfAbsent(TriggerCategory.community("flashes", "Flashing lights")));
    response = "{\"code\":\"23503\"}";
    assertFalse(
        data.addCommentIfWarningExists(new WarningComment(WARNING, ALICE.toString(), "Text")));
    final JSONObject sent = new JSONObject(requestBody);
    assertEquals("/rest/v1/community_warning_comments", requestPath);
    assertEquals(WARNING, sent.getString("warning_id"));
    assertEquals("Text", sent.getString("text"));
    assertFalse(sent.has("author_id"));
  }

  /**
   * Covers accidentally submitting an entity from another authenticated account.
   *
   * <ul>
   *   <li>Input: Bob's author UUID supplied to an adapter constructed for Alice.
   *   <li>Action: attempts both a warning and a comment write.
   *   <li>Output: both fail before HTTP, preserving the originally captured account.
   * </ul>
   */
  @Test
  void anotherAuthorsWarningAndCommentAreRejectedBeforeHttp() {
    final TriggerWarning wrong =
        new TriggerWarning(
            WARNING,
            "42",
            BOB.toString(),
            new TriggerCategory("violence", "Violence"),
            1,
            2,
            "Description",
            SeverityThreshold.HIGH);
    assertThrows(IllegalArgumentException.class, () -> data.saveWarning(wrong));
    assertThrows(
        IllegalArgumentException.class,
        () -> data.addCommentIfWarningExists(new WarningComment(WARNING, BOB.toString(), "Text")));
    assertEquals(0, requests.get());
  }

  /**
   * Covers missing or malformed credentials supplied after logout or an account switch.
   *
   * <ul>
   *   <li>Input: absent, empty, whitespace, control-character, or non-ASCII synthetic tokens.
   *   <li>Action: attempts a category read through the captured account's adapter.
   *   <li>Output: a safe session failure is raised without sending a request.
   * </ul>
   *
   * @param token invalid token fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "bad token", "token\nbad", "tokenΩ"})
  void missingOrMalformedTokensFailBeforeHttp(String token) {
    final IllegalStateException failure =
        assertThrows(IllegalStateException.class, () -> adapter(() -> token).listCategories());
    assertFalse(failure.getMessage().contains("tokenΩ"));
    assertEquals(0, requests.get());
  }

  /**
   * Covers the composition token source refusing an account that changed since opening the form.
   *
   * <ul>
   *   <li>Input: a captured-owner supplier that rejects the new account.
   *   <li>Action: attempts to save a warning from the old form.
   *   <li>Output: the failure propagates without sending either account's credentials.
   * </ul>
   */
  @Test
  void changedAccountSupplierStopsTheSubmissionBeforeHttp() {
    final SupabaseCommunityWarningDataAccessObject captured =
        adapter(
            () -> {
              throw new IllegalStateException("The account changed.");
            });
    assertThrows(IllegalStateException.class, () -> captured.saveWarning(warning(1, 2)));
    assertEquals(0, requests.get());
  }

  /**
   * Covers Auth, permission, missing-resource, conflict, rate-limit, and server failures.
   *
   * <ul>
   *   <li>Input: a non-success HTTP response containing a synthetic private diagnostic.
   *   <li>Action: tries to persist a warning.
   *   <li>Output: a safe exception reports the status and never publishes the response body.
   * </ul>
   *
   * @param failureStatus simulated provider status
   */
  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409, 429, 500, 503})
  void nonSuccessResponsesRaiseSafeFailures(int failureStatus) {
    status = failureStatus;
    response = "synthetic-private-diagnostic";
    final IllegalStateException failure =
        assertThrows(IllegalStateException.class, () -> data.saveWarning(warning(1, 2)));
    assertTrue(failure.getMessage().contains(Integer.toString(status)));
    assertFalse(failure.getMessage().contains(response));
  }

  /**
   * Covers malformed success data rather than treating invalid records as saved community data.
   *
   * <ul>
   *   <li>Input: invalid JSON, wrong shapes, null entries, or incomplete warning rows.
   *   <li>Action: reads a movie's warnings after an HTTP 200 response.
   *   <li>Output: the caller receives a controlled invalid-data failure.
   * </ul>
   *
   * @param malformed malformed success fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"not-json", "{}", "[null]", "[{}]"})
  void malformedSuccessfulResponsesRaiseControlledFailures(String malformed) {
    status = 200;
    response = malformed;
    final IllegalStateException failure =
        assertThrows(IllegalStateException.class, () -> data.findWarningsByMediaId("42"));
    assertEquals("Supabase returned invalid Community data.", failure.getMessage());
  }

  /**
   * Covers a malformed conflict response that must not be mistaken for an existing category.
   *
   * <ul>
   *   <li>Input: HTTP 409 with a non-JSON response body.
   *   <li>Action: tries to add a category.
   *   <li>Output: the adapter raises a safe status failure instead of an expected duplicate result.
   * </ul>
   */
  @Test
  void malformedConflictResponseDoesNotBecomeAnExpectedDuplicate() {
    status = 409;
    response = "synthetic-private-diagnostic";
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class,
            () -> data.addCategoryIfAbsent(TriggerCategory.community("flashes", "Description")));
    assertFalse(failure.getMessage().contains(response));
  }

  /**
   * Covers an unavailable service after a valid adapter has been composed.
   *
   * <ul>
   *   <li>Input: a loopback endpoint which is closed before a request.
   *   <li>Action: reads categories through the production HTTP path.
   *   <li>Output: IOException is translated into the adapter's safe persistence failure.
   * </ul>
   */
  @Test
  void connectionFailuresAreTranslatedForTheExistingFailureViews() {
    server.stop(0);
    assertThrows(UncheckedIOException.class, data::listCategories);
  }

  /**
   * Covers cancellation of a community HTTP request.
   *
   * <ul>
   *   <li>Input: the calling test thread is interrupted before HTTP dispatch.
   *   <li>Action: attempts a category request and restores test-thread state afterward.
   *   <li>Output: the interruption is reported and the interrupt flag remains set for the caller.
   * </ul>
   */
  @Test
  void interruptedRequestsRetainTheCallingThreadsCancellation() {
    Thread.currentThread().interrupt();
    try {
      assertThrows(IllegalStateException.class, data::listCategories);
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  private SupabaseCommunityWarningDataAccessObject adapter(Supplier<String> token) {
    return new SupabaseCommunityWarningDataAccessObject(
        project, "sb_publishable_fixture", ALICE, token);
  }

  private TriggerWarning warning(Integer start, Integer end) {
    return new TriggerWarning(
        WARNING,
        "42",
        ALICE.toString(),
        new TriggerCategory("violence", "Violence"),
        start,
        end,
        "Flashing lights — 警告",
        SeverityThreshold.HIGH);
  }

  private JSONObject warningRow() {
    return new JSONObject()
        .put("id", WARNING)
        .put("media_id", "42")
        .put("author_id", BOB.toString())
        .put("description", "Description")
        .put("severity", "HIGH")
        .put("start_seconds", JSONObject.NULL)
        .put("end_seconds", JSONObject.NULL)
        .put(
            "community_trigger_categories",
            new JSONObject()
                .put("name", "violence")
                .put("display_name", "Violence")
                .put("description", JSONObject.NULL));
  }

  private void respond(HttpExchange exchange) throws IOException {
    final int count = requests.incrementAndGet();
    requestPath = exchange.getRequestURI().toString();
    requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    authorization = exchange.getRequestHeaders().getFirst("Authorization");
    preference = exchange.getRequestHeaders().getFirst("Prefer");
    String body = response;
    if (paged) {
      final JSONArray page = new JSONArray();
      for (int index = 0; index < (count == 1 ? 100 : 1); index++) {
        page.put(
            new JSONObject()
                .put("name", "category-" + count + "-" + index)
                .put("display_name", "Category")
                .put("description", JSONObject.NULL));
      }
      body = page.toString();
    }
    final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
    if (bytes.length > 0) {
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }
}
