package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.supabase.SupabaseAuthDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.saved_movies.SavedMoviesInteractor;
import view.AnalyzeView;
import view.CommunityWarningsView;
import view.EditTriggerProfileView;
import view.LoginView;
import view.MovieCardPanel;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;
import view.SignupView;

/**
 * Exercises the application controls against a persistent loopback Supabase contract.
 *
 * <ul>
 *   <li>Input: production Swing composition and synthetic Auth, saved-row, and warning endpoints.
 *   <li>Action: runs isolated child applications, preserving server rows across their restarts.
 *   <li>Output: assertions verify private saved collections, shared warnings, and failure views.
 * </ul>
 *
 * <p>SOLID: DIP substitutes service endpoints at composition. Pattern: integration fixture around
 * Builder and the existing persistence Adapters. This fixture does not prove hosted RLS policies.
 */
class SupabaseStorageApplicationIntegrationTest {
  private static final String ALICE = "11111111-1111-4111-8111-111111111111";
  private static final String BOB = "22222222-2222-4222-8222-222222222222";
  private static final String MOVIE_ID = "90001";
  private static final String DESCRIPTION = "A brief fixture warning supplied through the form.";
  private HttpServer server;
  private URI project;
  private final Map<String, Map<String, JSONObject>> saved = new ConcurrentHashMap<>();
  private final List<JSONObject> warnings = new CopyOnWriteArrayList<>();
  private final AtomicReference<Throwable> fixtureFailure = new AtomicReference<>();
  private final AtomicInteger savedWrites = new AtomicInteger();
  private final AtomicInteger warningWrites = new AtomicInteger();
  private final AtomicInteger reviewWrites = new AtomicInteger();
  private final AtomicInteger likeWrites = new AtomicInteger();
  private final AtomicInteger logouts = new AtomicInteger();
  private boolean rejectWrites;
  private boolean rejectDeletes;
  private int searchStatus = 200;
  private int detailsStatus = 200;
  private String searchResponse;
  private final List<URI> movieRequests = new CopyOnWriteArrayList<>();
  private final AtomicInteger savedDeletes = new AtomicInteger();
  private final AtomicInteger profileCreates = new AtomicInteger();
  private final AtomicInteger preferenceReads = new AtomicInteger();
  private boolean serveAnalyzePreferences;
  private boolean rejectPreferenceReads;
  @TempDir Path directory;

  /** Starts a synthetic cloud service; actual account files and credentials are never accessed. */
  @BeforeEach
  void startProjectFixture() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::handle);
    server.start();
    project = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
  }

  /** Stops the fixture after all child applications have exited. */
  @AfterEach
  void stopProjectFixture() {
    server.stop(0);
  }

  /**
   * Covers Save, restart, account isolation, profile Remove, and shared warning submission.
   *
   * <ul>
   *   <li>Input: Alice and Bob use the actual login, search, movie, profile, and warning controls.
   *   <li>Action: Alice saves/submits, Bob opens the shared warning and saves privately, and a
   *       restarted Alice application reads then removes its saved movie.
   *   <li>Output: rows persist across applications; deletion affects only Alice and no CSV/TSV
   *       fallback files are created.
   * </ul>
   */
  @Test
  void controlsPersistCloudRowsAcrossRestartsAndKeepSavedCollectionsPrivate() throws Exception {
    runScenario("alice-save-warning");
    assertEquals(1, saved.get(ALICE).size());
    assertEquals(1, warnings.size());
    assertEquals(ALICE, warnings.get(0).getString("author_id"));
    assertEquals(DESCRIPTION, warnings.get(0).getString("description"));

    runScenario("bob-view-warning");
    assertEquals(1, saved.get(ALICE).size());
    assertEquals(1, saved.get(BOB).size());
    assertEquals(1, warnings.size());

    runScenario("alice-restart-remove");
    assertTrue(saved.get(ALICE).isEmpty());
    assertEquals(1, saved.get(BOB).size());
    assertTrue(logouts.get() >= 1, "Sign Out must revoke the active cloud session.");
    assertEquals(2, savedWrites.get());
    assertEquals(1, warningWrites.get());
    assertEquals(2, reviewWrites.get());
    assertEquals(1, likeWrites.get());
  }

  /**
   * Covers unavailable cloud writes through the same Save and warning Submit buttons.
   *
   * <ul>
   *   <li>Input: logged-in Alice and a project fixture returning HTTP 503 for writes.
   *   <li>Action: requests Save and submits a completed warning form.
   *   <li>Output: the UI reports failures, preserves the warning text, creates no cloud rows, and
   *       never silently writes local fallback files.
   * </ul>
   */
  @Test
  void rejectedCloudWritesKeepFailureViewsAndNeverFallBackToLocalFiles() throws Exception {
    rejectWrites = true;
    runScenario("write-failures");
    assertTrue(saved.values().stream().allMatch(Map::isEmpty));
    assertTrue(warnings.isEmpty());
    assertEquals(1, savedWrites.get());
    assertEquals(1, warningWrites.get());
  }

  /** Scenario: guest search and rejected login recover without exposing account-owned data. */
  @Test
  void guestSearchAndFailedLoginRecoverWithoutLeakingAccountState() throws Exception {
    runScenario("guest-login-recovery");
    assertNullFixtureFailure();
    assertEquals(1, logouts.get());
  }

  /** Scenario: signed-in subtitle analysis uses Supabase selections after account CSV deletion. */
  @Test
  void signedInAnalysisUsesCloudPreferencesWithoutRecreatingAccountCsvFiles() throws Exception {
    serveAnalyzePreferences = true;
    runScenario("api-analyze-cloud-preferences");
    assertTrue(preferenceReads.get() >= 1, "Analyze must retrieve the authenticated preferences.");
    assertEquals(0, savedWrites.get());
    assertTrue(movieRequests.isEmpty());
  }

  /**
   * Scenario: guests can analyze subtitles without an account CSV or authenticated profile read.
   */
  @Test
  void guestAnalysisWorksWithoutAccountCsvFilesOrCloudPreferenceRequests() throws Exception {
    runScenario("api-guest-analyze");
    assertEquals(0, preferenceReads.get());
    assertEquals(0, savedWrites.get());
    assertTrue(movieRequests.isEmpty());
  }

  /**
   * Scenario: unavailable cloud preferences use default analysis settings without a CSV fallback.
   */
  @Test
  void unavailableCloudPreferencesUseDefaultAnalysisWithoutCsvFallback() throws Exception {
    rejectPreferenceReads = true;
    runScenario("api-analyze-preference-fallback");
    assertTrue(preferenceReads.get() >= 1);
    assertEquals(0, savedWrites.get());
    assertTrue(movieRequests.isEmpty());
  }

  /**
   * Runs a named application workflow for this fixture or the related API composition tests.
   *
   * @param name scenario selected by the parent JUnit test
   * @throws Exception if a child application fails or times out
   */
  void runScenario(String name) throws Exception {
    final Path work = Files.createDirectory(directory.resolve(name));
    final Path home = Files.createDirectory(work.resolve("home"));
    final Path log = work.resolve("application.log");
    final String classpath =
        java.util.Arrays.stream(
                System.getProperty(
                        "surefire.test.class.path", System.getProperty("java.class.path"))
                    .split(File.pathSeparator))
            .map(entry -> Path.of(entry).toAbsolutePath().toString())
            .collect(Collectors.joining(File.pathSeparator));
    final ProcessBuilder command =
        new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Djava.awt.headless=true",
            "-Duser.home=" + home,
            "-cp",
            classpath,
            Scenario.class.getName(),
            name);
    command.directory(work.toFile());
    command.redirectErrorStream(true);
    command.redirectOutput(log.toFile());
    for (String value : List.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS")) {
      command.environment().remove(value);
    }
    command.environment().put("SUPABASE_URL", project.toString());
    command.environment().put("SUPABASE_MOVIE_FUNCTION", "movie-api");
    command.environment().put("SUPABASE_KEY", "sb_publishable_fixture");
    command.environment().put("SUPABASE_PUBLISHABLE_KEY", "sb_publishable_fixture");
    final Process child = command.start();
    try {
      assertTrue(
          child.waitFor(45, TimeUnit.SECONDS), "Cloud application scenario timed out: " + name);
      assertNullFixtureFailure();
      assertEquals(0, child.exitValue(), () -> readLog(log));
      assertFalse(Files.exists(work.resolve("users.csv")), "Account CSV must not be recreated.");
      assertFalse(
          Files.exists(work.resolve("trigger_preferences.csv")),
          "Trigger preferences must remain in Supabase.");
      assertFalse(Files.exists(work.resolve("saved_movies.csv")));
      assertFalse(Files.exists(home.resolve(".trigger-warnings/community.tsv")));
    } finally {
      if (child.isAlive()) {
        child.destroyForcibly();
        child.waitFor(5, TimeUnit.SECONDS);
      }
    }
  }

  private void assertNullFixtureFailure() {
    if (fixtureFailure.get() != null) {
      throw new AssertionError(
          "An application request violated the cloud fixture contract.", fixtureFailure.get());
    }
  }

  private static String readLog(Path log) {
    try {
      return Files.readString(log);
    } catch (IOException exception) {
      return "The isolated application log could not be read.";
    }
  }

  private void handle(HttpExchange exchange) throws IOException {
    try {
      final String path = exchange.getRequestURI().getPath();
      final String text =
          new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
      final JSONArray batch = text.startsWith("[") ? new JSONArray(text) : null;
      final JSONObject body =
          batch != null
              ? (batch.isEmpty() ? new JSONObject() : batch.getJSONObject(0))
              : text.isBlank() ? new JSONObject() : new JSONObject(text);
      final Map<String, String> query = query(exchange.getRequestURI());
      if ("/functions/v1/movie-api".equals(path)) {
        movieRequest(exchange, query);
      } else if ("/rest/v1/rpc/get_login_email".equals(path)) {
        final String username = body.getString("p_username");
        assertTrue(List.of("Alice", "Bob", "Charlie").contains(username));
        respond(
            exchange,
            200,
            "Charlie".equals(username)
                ? "null"
                : JSONObject.quote(username.toLowerCase() + "@users.invalid"));
      } else if ("/auth/v1/signup".equals(path)) {
        assertEquals("fixture-password", body.getString("password"));
        assertTrue(body.getString("email").endsWith("@users.triggerwarning.app"));
        respond(exchange, 200, session(ALICE).toString());
      } else if ("/rest/v1/profiles".equals(path)) {
        assertEquals("POST", exchange.getRequestMethod());
        assertEquals(ALICE, owner(exchange));
        assertEquals(ALICE, body.getString("id"));
        assertEquals("Charlie", body.getString("username"));
        profileCreates.incrementAndGet();
        respond(exchange, 201, "");
      } else if ("/auth/v1/token".equals(path)) {
        assertEquals("password", query.get("grant_type"));
        final boolean alice = "alice@users.invalid".equals(body.getString("email"));
        assertTrue(alice || "bob@users.invalid".equals(body.getString("email")));
        if ("wrong-password".equals(body.getString("password"))) {
          respond(exchange, 400, "{\"error_description\":\"Invalid login credentials\"}");
          return;
        }
        assertEquals("fixture-password", body.getString("password"));
        respond(exchange, 200, session(alice ? ALICE : BOB).toString());
      } else if ("/auth/v1/logout".equals(path)) {
        owner(exchange);
        logouts.incrementAndGet();
        respond(exchange, 204, "");
      } else if ("/rest/v1/trigger_preferences".equals(path)) {
        final String account = owner(exchange);
        assertEquals("eq." + account, query.get("user_id"));
        preferenceReads.incrementAndGet();
        final JSONArray preferences = new JSONArray();
        if (serveAnalyzePreferences && ALICE.equals(account)) {
          preferences.put(
              new JSONObject()
                  .put("category", "spiders")
                  .put("severity_threshold", 2)
                  .put("warning_response", "SHOW_WARNING")
                  .put("is_selected", true));
        }
        respond(
            exchange,
            rejectPreferenceReads ? 503 : 200,
            rejectPreferenceReads
                ? "{\"code\":\"preferences_unavailable\"}"
                : preferences.toString());
      } else if ("/rest/v1/movie_saved_items".equals(path)) {
        savedRequest(exchange, body, query);
      } else if ("/rest/v1/community_trigger_categories".equals(path)) {
        owner(exchange);
        final JSONArray categories = new JSONArray();
        for (String name :
            List.of("blood", "death", "guns", "self_harm", "spiders", "substance_use")) {
          categories.put(
              new JSONObject()
                  .put("name", name)
                  .put("display_name", name)
                  .put("description", JSONObject.NULL));
        }
        respond(exchange, 200, categories.put(category()).toString());
      } else if ("/rest/v1/rpc/community_owns_warning".equals(path)) {
        assertEquals("POST", exchange.getRequestMethod());
        assertEquals(warnings.get(0).getString("id"), body.getString("report_id"));
        respond(exchange, 200, Boolean.toString(ALICE.equals(owner(exchange))));
      } else if ("/rest/v1/community_warning_reviews".equals(path)
          && "GET".equals(exchange.getRequestMethod())) {
        // The timeline and in-page details read existing reviews for any signed-in user.
        owner(exchange);
        respond(exchange, 200, "[]");
      } else if ("/rest/v1/community_warning_reviews".equals(path)) {
        assertEquals(BOB, owner(exchange));
        assertEquals("POST", exchange.getRequestMethod());
        assertEquals(warnings.get(0).getString("id"), body.getString("warning_id"));
        assertEquals("INACCURATE", body.getString("severity_review"));
        assertFalse(body.has("reviewer_id"));
        if (reviewWrites.incrementAndGet() == 1) {
          respond(exchange, 201, "");
        } else {
          respond(exchange, 409, "{\"code\":\"23505\"}");
        }
      } else if ("/rest/v1/community_warning_likes".equals(path)) {
        assertEquals(BOB, owner(exchange));
        assertEquals("POST", exchange.getRequestMethod());
        assertEquals(warnings.get(0).getString("id"), body.getString("warning_id"));
        assertFalse(body.has("liker_id"));
        likeWrites.incrementAndGet();
        respond(exchange, 201, "");
      } else if ("/rest/v1/rpc/community_my_warnings".equals(path)) {
        // My Profile reads back the signed-in account's own warnings, anonymous ones included.
        final String owner = owner(exchange);
        final JSONArray mine = new JSONArray();
        for (JSONObject warning : warnings) {
          if (owner.equals(warning.optString("author_id"))) {
            mine.put(warning);
          }
        }
        respond(exchange, 200, mine.toString());
      } else if ("/rest/v1/rpc/community_my_warning_reviews".equals(path)) {
        // My Profile reads back the signed-in account's own accuracy reviews.
        owner(exchange);
        respond(exchange, 200, "[]");
      } else if ("/rest/v1/community_trigger_warnings".equals(path)
          || "/rest/v1/community_warning_display".equals(path)) {
        warningRequest(exchange, body, query);
      } else if ("/rest/v1/media_timelines".equals(path)) {
        owner(exchange);
        if ("GET".equals(exchange.getRequestMethod())) {
          respond(exchange, 200, "[]");
        } else {
          assertEquals("POST", exchange.getRequestMethod());
          assertTrue(body.has("media_id"));
          assertTrue(body.has("owner_id"));
          respond(exchange, 201, "");
        }
      } else if ("/rest/v1/consolidated_warnings".equals(path)) {
        owner(exchange);
        if ("GET".equals(exchange.getRequestMethod())) {
          respond(exchange, 200, "[]");
        } else if ("DELETE".equals(exchange.getRequestMethod())) {
          respond(exchange, 204, "");
        } else {
          assertEquals("POST", exchange.getRequestMethod());
          assertNotNull(batch);
          respond(exchange, 201, "");
        }
      } else {
        throw new AssertionError("Unexpected project endpoint: " + path);
      }
    } catch (Throwable failure) {
      fixtureFailure.compareAndSet(null, failure);
      respond(exchange, 500, "{\"code\":\"fixture_contract_failure\"}");
    }
  }

  private void savedRequest(HttpExchange exchange, JSONObject body, Map<String, String> query)
      throws IOException {
    final String owner = owner(exchange);
    final Map<String, JSONObject> rows =
        saved.computeIfAbsent(owner, ignored -> new ConcurrentHashMap<>());
    switch (exchange.getRequestMethod()) {
      case "GET":
        assertEquals("eq." + owner, query.get("user_id"));
        respond(exchange, 200, new JSONArray(rows.values()).toString());
        break;
      case "POST":
        savedWrites.incrementAndGet();
        assertEquals("user_id,movie_id", query.get("on_conflict"));
        assertEquals(owner, body.getString("user_id"));
        assertEquals(Long.parseLong(MOVIE_ID), body.getLong("movie_id"));
        if (rejectWrites) {
          respond(exchange, 503, "{\"code\":\"storage_unavailable\"}");
        } else {
          rows.put(MOVIE_ID, body);
          respond(exchange, 201, "");
        }
        break;
      case "DELETE":
        assertEquals("eq." + owner, query.get("user_id"));
        assertEquals("eq." + MOVIE_ID, query.get("movie_id"));
        savedDeletes.incrementAndGet();
        if (rejectDeletes) {
          respond(exchange, 503, "{\"code\":\"storage_unavailable\"}");
        } else {
          rows.remove(MOVIE_ID);
          respond(exchange, 204, "");
        }
        break;
      default:
        throw new AssertionError("Unexpected saved-movie operation.");
    }
  }

  /** Configures a provider failure or empty response before a child starts. */
  void configureMovieResponse(int searchCode, String searchBody, int detailsCode) {
    searchStatus = searchCode;
    searchResponse = searchBody;
    detailsStatus = detailsCode;
  }

  /** Configures a rejected cloud removal without changing the fixture's stored movie. */
  void rejectMovieRemovals() {
    rejectDeletes = true;
  }

  /** Returns the ordered provider calls made by the real movie HTTP adapter. */
  List<URI> movieRequests() {
    return List.copyOf(movieRequests);
  }

  /** Returns confirmed fixture save requests for assertions in related composition tests. */
  int movieWrites() {
    return savedWrites.get();
  }

  /** Returns fixture removal requests, including explicitly rejected requests. */
  int movieDeletes() {
    return savedDeletes.get();
  }

  /** Returns the number of records belonging to Alice, not another account's collection. */
  int aliceSavedCount() {
    return saved.getOrDefault(ALICE, Map.of()).size();
  }

  /** Returns profile creations confirmed by the synthetic Supabase endpoint. */
  int profileCreates() {
    return profileCreates.get();
  }

  private static JSONObject movieJson() {
    return new JSONObject()
        .put("id", Long.parseLong(MOVIE_ID))
        .put("name", "Cloud Fixture")
        .put("releaseYear", 2024)
        .put("itemTypeName", "Movie")
        .put("itemTypeId", 15)
        .put("genres", new JSONArray().put("Drama"))
        .put("posterImage", JSONObject.NULL)
        .put("overview", "Fixture metadata already loaded by the movie use case.")
        .put("topicItemStats", new JSONArray());
  }

  private void movieRequest(HttpExchange exchange, Map<String, String> query) throws IOException {
    movieRequests.add(exchange.getRequestURI());
    assertEquals("GET", exchange.getRequestMethod());
    assertEquals("sb_publishable_fixture", exchange.getRequestHeaders().getFirst("apikey"));
    final String action = query.get("action");
    if ("search".equals(action)) {
      if ("Missing movie".equals(query.get("query"))) {
        respond(exchange, 200, "[]");
        return;
      }
      assertEquals("Cloud Fixture", query.get("query"));
      respond(
          exchange,
          searchStatus,
          searchResponse == null ? new JSONArray().put(movieJson()).toString() : searchResponse);
    } else if ("ratings".equals(action)) {
      assertEquals(MOVIE_ID, query.get("id"));
      respond(exchange, 200, "[]");
    } else {
      assertEquals("details", action);
      assertEquals(MOVIE_ID, query.get("id"));
      respond(
          exchange,
          detailsStatus,
          detailsStatus == 200 ? movieJson().toString() : "{\"error\":\"not_found\"}");
    }
  }

  private void warningRequest(HttpExchange exchange, JSONObject body, Map<String, String> query)
      throws IOException {
    if ("POST".equals(exchange.getRequestMethod())) {
      final String owner = owner(exchange);
      warningWrites.incrementAndGet();
      assertEquals(MOVIE_ID, body.getString("media_id"));
      assertEquals("violence", body.getString("category_name"));
      assertEquals("HIGH", body.getString("severity"));
      assertEquals(0, body.getInt("start_seconds"));
      assertEquals(10, body.getInt("end_seconds"));
      assertFalse(body.has("author_id"), "Supabase supplies author_id from the bearer identity.");
      if (rejectWrites) {
        respond(exchange, 503, "{\"code\":\"storage_unavailable\"}");
      } else {
        warnings.add(
            new JSONObject(body.toString())
                .put("author_id", owner)
                .put("community_trigger_categories", category()));
        respond(exchange, 201, "");
      }
    } else if (query.containsKey("author_id")) {
      // My Profile lists the warnings the signed-in account added.
      assertEquals("GET", exchange.getRequestMethod());
      final String owner = owner(exchange);
      assertEquals("eq." + owner, query.get("author_id"));
      final JSONArray mine = new JSONArray();
      for (JSONObject warning : warnings) {
        if (owner.equals(warning.optString("author_id"))) {
          mine.put(warning);
        }
      }
      respond(exchange, 200, mine.toString());
    } else {
      assertEquals("GET", exchange.getRequestMethod());
      assertEquals("eq." + MOVIE_ID, query.get("media_id"));
      respond(exchange, 200, new JSONArray(warnings).toString());
    }
  }

  private static JSONObject category() {
    return new JSONObject()
        .put("name", "violence")
        .put("display_name", "Violence")
        .put("description", JSONObject.NULL);
  }

  private static JSONObject session(String owner) {
    return new JSONObject()
        .put("access_token", "fixture-" + owner)
        .put("refresh_token", "refresh-" + owner)
        .put("expires_at", Instant.now().plusSeconds(3600).getEpochSecond())
        .put("expires_in", 3600)
        .put("user", new JSONObject().put("id", owner));
  }

  private static String owner(HttpExchange exchange) {
    final String token = exchange.getRequestHeaders().getFirst("Authorization");
    assertNotNull(token);
    assertTrue(token.equals("Bearer fixture-" + ALICE) || token.equals("Bearer fixture-" + BOB));
    return token.substring("Bearer fixture-".length());
  }

  private static Map<String, String> query(URI uri) {
    final Map<String, String> values = new HashMap<>();
    if (uri.getRawQuery() != null) {
      for (String part : uri.getRawQuery().split("&")) {
        final String[] entry = part.split("=", 2);
        values.put(
            URLDecoder.decode(entry[0], StandardCharsets.UTF_8),
            entry.length == 2 ? URLDecoder.decode(entry[1], StandardCharsets.UTF_8) : "");
      }
    }
    return values;
  }

  private static void respond(HttpExchange exchange, int status, String body) throws IOException {
    final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
    if (bytes.length > 0) {
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }

  /** Child application entry point using only synthetic endpoints and a temporary workdir/home. */
  public static final class Scenario {
    private Scenario() {}

    /**
     * Drives one child application's real controls without opening a frame or touching user data.
     *
     * <ul>
     *   <li>Input: a scenario name and loopback Supabase settings from the parent fixture.
     *   <li>Action: composes existing views and executes the selected account/storage workflow.
     *   <li>Output: assertions return a zero or failing process status to the parent JUnit test.
     * </ul>
     *
     * @param args the requested storage workflow
     */
    public static void main(String[] args) {
      try {
        final AtomicReference<JPanel> panel = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> panel.set(buildApplication()));
        final JPanel application = panel.get();
        final String scenario = args[0];
        final boolean bob = "bob-view-warning".equals(scenario);
        if ("guest-login-recovery".equals(scenario)) {
          guestLoginRecovery(application);
        } else if (scenario.startsWith("api-")) {
          runApiScenario(application, scenario);
        } else {
          login(application, bob ? "Bob" : "Alice");
          if ("alice-restart-remove".equals(args[0])) {
            openProfile(application);
            await(
                () ->
                    all(first(application, ProfileOverviewView.class), MovieCardPanel.class).size()
                        == 1);
            SwingUtilities.invokeAndWait(
                () -> button(first(application, ProfileOverviewView.class), "Remove").doClick());
            await(
                () ->
                    all(first(application, ProfileOverviewView.class), MovieCardPanel.class)
                        .isEmpty());
            signOut(application);
          } else {
            if (bob) {
              openProfile(application);
              assertProfileSavedCount(application, 0);
              SwingUtilities.invokeAndWait(
                  () ->
                      button(first(application, ProfileOverviewView.class), "← Back to search")
                          .doClick());
            }
            openDetails(application);
            saveMovie(application, "write-failures".equals(args[0]));
            if (bob) {
              final CommunityWarningsView community = openReportDetails(application);
              assertTrue(all(community, JList.class).isEmpty());
              assertTrue(texts(community).stream().anyMatch(value -> value.contains(DESCRIPTION)));
              SwingUtilities.invokeAndWait(
                  () -> {
                    final JButton submit = button(community, "Submit review");
                    final javax.swing.JRadioButton severity =
                        all(community, javax.swing.JRadioButton.class).stream()
                            .filter(
                                option ->
                                    "Severity: Inaccurate"
                                        .equals(option.getAccessibleContext().getAccessibleName()))
                            .findFirst()
                            .orElseThrow();
                    assertFalse(submit.isEnabled());
                    severity.doClick(0);
                    assertTrue(submit.isEnabled());
                    submit.doClick(0);
                    assertTrue(
                        labels(community).contains("Review submitted. Severity: Inaccurate"));
                    assertTrue(first(application, MovieMetadataPanel.class).isVisible());
                  });
              final CommunityWarningsView reopened = openReportDetails(application);
              SwingUtilities.invokeAndWait(
                  () -> {
                    all(reopened, javax.swing.JRadioButton.class).stream()
                        .filter(
                            option ->
                                "Severity: Inaccurate"
                                    .equals(option.getAccessibleContext().getAccessibleName()))
                        .findFirst()
                        .orElseThrow()
                        .doClick(0);
                    button(reopened, "Submit review").doClick(0);
                    assertTrue(
                        labels(reopened).contains("You have already reviewed this warning."));
                    assertFalse(first(application, MovieMetadataPanel.class).isVisible());
                    final JButton like = button(reopened, "Like warning");
                    like.doClick(0);
                    assertFalse(like.isEnabled());
                    assertTrue(labels(reopened).contains("Liked."));
                    button(reopened, "Cancel review").doClick(0);
                    assertTrue(first(application, MovieMetadataPanel.class).isVisible());
                  });
            } else {
              submitWarning(application, "write-failures".equals(args[0]));
            }
          }
        }
        assertFalse(Files.exists(Path.of("saved_movies.csv")));
        assertFalse(
            Files.exists(
                Path.of(System.getProperty("user.home"), ".trigger-warnings", "community.tsv")));
        System.out.println("Cloud storage application scenario passed.");
        System.exit(0);
      } catch (Throwable failure) {
        failure.printStackTrace();
        System.exit(1);
      }
    }

    private static void runApiScenario(JPanel app, String scenario) throws Exception {
      if ("api-signup".equals(scenario)) {
        SwingUtilities.invokeAndWait(
            () -> {
              button(first(app, LoginView.class), "Sign Up").doClick();
              final SignupView signup = first(app, SignupView.class);
              first(signup, JTextField.class).setText("Charlie");
              for (JPasswordField field : all(signup, JPasswordField.class)) {
                field.setText("fixture-password");
              }
              button(signup, "Sign up").doClick();
            });
        await(() -> first(app, ProfileOverviewView.class).isVisible());
        return;
      }
      final boolean guest = scenario.startsWith("api-guest");
      if (guest) {
        SwingUtilities.invokeAndWait(
            () -> button(first(app, LoginView.class), "Explore").doClick());
      } else {
        login(app, "Alice");
      }
      if ("api-analyze-cloud-preferences".equals(scenario)
          || "api-guest-analyze".equals(scenario)
          || "api-analyze-preference-fallback".equals(scenario)) {
        analyzeSubtitles(app, guest, "api-analyze-preference-fallback".equals(scenario));
        return;
      }
      if ("api-search-error".equals(scenario) || "api-search-empty".equals(scenario)) {
        search(app, "Cloud Fixture");
        final String expected =
            "api-search-error".equals(scenario)
                ? "The movie provider credential configured on the server is missing or rejected."
                : String.format(
                    use_case.search_movie.SearchMovieInteractor.NO_RESULTS_MESSAGE,
                    "Cloud Fixture");
        await(() -> labels(first(app, SearchMovieView.class)).contains(expected));
        assertTrue(all(first(app, SearchMovieView.class), MovieCardPanel.class).isEmpty());
        return;
      }
      if ("api-details-missing".equals(scenario)) {
        search(app, "Cloud Fixture");
        await(() -> all(first(app, SearchMovieView.class), MovieCardPanel.class).size() == 1);
        SwingUtilities.invokeAndWait(
            () -> button(first(app, SearchMovieView.class), "View details").doClick());
        await(
            () ->
                named(app, "movieStatus", JLabel.class)
                    .getText()
                    .toLowerCase()
                    .contains("movienotfound"));
        assertFalse(named(app, "saveMovieButton", JButton.class).isEnabled());
        assertEquals("", named(app, "description", JTextArea.class).getText());
        return;
      }
      openDetails(app);
      SwingUtilities.invokeAndWait(
          () -> {
            assertTrue(named(app, "movieTitle", JLabel.class).getText().contains("Cloud Fixture"));
            assertEquals(
                "Fixture metadata already loaded by the movie use case.",
                named(app, "description", JTextArea.class).getText());
          });
      if (guest) {
        await(
            () ->
                named(app, "savedMovieStatus", JLabel.class)
                    .getText()
                    .contains(SavedMoviesInteractor.NOT_LOGGED_IN_MESSAGE));
        assertFalse(named(app, "saveMovieButton", JButton.class).isEnabled());
        SwingUtilities.invokeAndWait(
            () -> button(first(app, MovieMetadataPanel.class), "Back to search").doClick());
        SwingUtilities.invokeAndWait(
            () -> button(first(app, SearchMovieView.class), "My Profile").doClick());
        assertTrue(first(app, LoginView.class).isVisible());
        if ("api-guest-login-reset".equals(scenario)) {
          login(app, "Alice");
          assertResetSearch(app);
        }
        return;
      }
      if ("api-account-reset".equals(scenario)) {
        SwingUtilities.invokeAndWait(
            () -> button(first(app, MovieMetadataPanel.class), "Back to search").doClick());
        openProfile(app);
        signOut(app);
        login(app, "Bob");
        assertResetSearch(app);
        return;
      }
      if ("api-save-remove-details".equals(scenario) || "api-remove-failure".equals(scenario)) {
        saveMovie(app, false);
        SwingUtilities.invokeAndWait(() -> named(app, "saveMovieButton", JButton.class).doClick());
        if ("api-remove-failure".equals(scenario)) {
          await(
              () ->
                  named(app, "savedMovieStatus", JLabel.class)
                      .getText()
                      .contains(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE));
          assertEquals("Remove from saved", named(app, "saveMovieButton", JButton.class).getText());
        } else {
          await(
              () ->
                  "Save this movie".equals(named(app, "saveMovieButton", JButton.class).getText())
                      && named(app, "saveMovieButton", JButton.class).isEnabled());
        }
        return;
      }
      if ("api-save-remove-profile".equals(scenario)) {
        saveMovie(app, false);
        SwingUtilities.invokeAndWait(
            () -> button(first(app, MovieMetadataPanel.class), "Back to search").doClick());
        openProfile(app);
        await(() -> all(first(app, ProfileOverviewView.class), MovieCardPanel.class).size() == 1);
        SwingUtilities.invokeAndWait(
            () -> button(first(app, ProfileOverviewView.class), "Remove").doClick());
        await(() -> all(first(app, ProfileOverviewView.class), MovieCardPanel.class).isEmpty());
        return;
      }
      SwingUtilities.invokeAndWait(
          () -> button(first(app, MovieMetadataPanel.class), "Back to search").doClick());
      openProfile(app);
      SwingUtilities.invokeAndWait(
          () -> button(first(app, ProfileOverviewView.class), "Manage Preferences").doClick());
      await(() -> first(app, EditTriggerProfileView.class).isVisible());
      SwingUtilities.invokeAndWait(
          () -> button(first(app, EditTriggerProfileView.class), "Cancel").doClick());
      await(() -> first(app, ProfileOverviewView.class).isVisible());
      signOut(app);
      SwingUtilities.invokeAndWait(
          () -> {
            final LoginView login = first(app, LoginView.class);
            assertEquals("", first(login, JTextField.class).getText());
            assertEquals(0, first(login, JPasswordField.class).getPassword().length);
          });
    }

    private static void analyzeSubtitles(JPanel app, boolean guest, boolean preferenceFallback)
        throws Exception {
      final Path subtitles = Path.of("analysis-fixture.srt");
      Files.writeString(subtitles, "1\n00:00:01,000 --> 00:00:02,000\nSpiders and blood.\n\n");
      SwingUtilities.invokeAndWait(
          () -> button(first(app, SearchMovieView.class), "+ Upload Media").doClick());
      final AnalyzeView analyze = first(app, AnalyzeView.class);
      assertTrue(analyze.isVisible());
      // Substitute only the native file chooser; the composed Analyze action remains unchanged.
      final java.lang.reflect.Field chosenFile = AnalyzeView.class.getDeclaredField("chosenFile");
      chosenFile.setAccessible(true);
      chosenFile.set(analyze, subtitles.toFile());
      SwingUtilities.invokeAndWait(
          () -> {
            final JButton submit = button(analyze, "Analyze");
            submit.setEnabled(true);
            submit.doClick();
          });
      SwingUtilities.invokeAndWait(
          () -> {
            final JTable table = first(analyze, JTable.class);
            if (guest || preferenceFallback) {
              assertEquals(2, table.getRowCount());
              for (int row = 0; row < table.getRowCount(); row++) {
                assertEquals(Boolean.TRUE, table.getValueAt(row, 0));
                assertEquals("Not set", table.getValueAt(row, 7));
              }
            } else {
              assertEquals(1, table.getRowCount());
              assertEquals(Boolean.TRUE, table.getValueAt(0, 0));
              assertEquals("Spiders", table.getValueAt(0, 3));
              assertEquals("Show warning", table.getValueAt(0, 7));
            }
          });
    }

    private static void search(JPanel app, String query) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            named(app, "movieSearchQuery", JTextField.class).setText(query);
            named(app, "movieSearchButton", JButton.class).doClick();
          });
    }

    private static void assertResetSearch(JPanel app) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            assertEquals("", named(app, "movieSearchQuery", JTextField.class).getText());
            assertTrue(all(first(app, SearchMovieView.class), MovieCardPanel.class).isEmpty());
          });
    }

    private static JPanel buildApplication() {
      return new AppBuilder()
          .addLoginView()
          .addSignupView()
          .addLoggedInView()
          .addSearchMovieView()
          .addProfileOverviewView()
          .addEditTriggerProfileView()
          .addAnalyzeView()
          .addSignupUseCase()
          .addLoginUseCase()
          .addChangePasswordUseCase()
          .addLogoutUseCase()
          .addProfileOverviewUseCase()
          .addEditTriggerProfileUseCase()
          .addSearchMovieUseCase()
          .addAnalyzeUseCase()
          .buildContent();
    }

    private static void guestLoginRecovery(JPanel application) throws Exception {
      final LoginView loginView = first(application, LoginView.class);
      final SearchMovieView searchView = first(application, SearchMovieView.class);
      SwingUtilities.invokeAndWait(() -> button(loginView, "Explore").doClick());
      await(searchView::isVisible);
      SwingUtilities.invokeAndWait(
          () -> {
            named(application, "movieSearchQuery", JTextField.class).setText("Missing movie");
            named(application, "movieSearchButton", JButton.class).doClick();
          });
      await(
          () ->
              all(searchView, JLabel.class).stream()
                  .anyMatch(
                      label ->
                          "No movies were found for \"Missing movie\".".equals(label.getText())));
      SwingUtilities.invokeAndWait(
          () -> {
            named(application, "movieSearchQuery", JTextField.class).setText("Cloud Fixture");
            named(application, "movieSearchButton", JButton.class).doClick();
          });
      await(() -> all(searchView, MovieCardPanel.class).size() == 1);
      SwingUtilities.invokeAndWait(() -> button(searchView, "My Profile").doClick());
      await(loginView::isVisible);
      SwingUtilities.invokeAndWait(
          () -> {
            first(loginView, JTextField.class).setText("Alice");
            first(loginView, JPasswordField.class).setText("wrong-password");
            button(loginView, "Log In").doClick();
          });
      await(
          () ->
              all(loginView, JLabel.class).stream()
                  .anyMatch(
                      label ->
                          SupabaseAuthDataAccessObject.INCORRECT_CREDENTIALS.equals(
                              label.getText())));
      assertTrue(loginView.isVisible());
      assertFalse(searchView.isVisible());
      login(application, "Alice");
      openProfile(application);
      assertProfileSavedCount(application, 0);
      signOut(application);
    }

    private static void login(JPanel application, String username) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            final LoginView login = first(application, LoginView.class);
            first(login, JTextField.class).setText(username);
            first(login, JPasswordField.class).setText("fixture-password");
            button(login, "Log In").doClick();
          });
      await(() -> first(application, SearchMovieView.class).isVisible());
    }

    private static void openProfile(JPanel application) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> button(first(application, SearchMovieView.class), "My Profile").doClick());
      await(() -> first(application, ProfileOverviewView.class).isVisible());
    }

    private static void assertProfileSavedCount(JPanel application, int count) throws Exception {
      SwingUtilities.invokeAndWait(
          () ->
              assertEquals(
                  count,
                  all(first(application, ProfileOverviewView.class), MovieCardPanel.class).size()));
    }

    private static void openDetails(JPanel application) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            named(application, "movieSearchQuery", JTextField.class).setText("Cloud Fixture");
            named(application, "movieSearchButton", JButton.class).doClick();
          });
      await(() -> all(first(application, SearchMovieView.class), MovieCardPanel.class).size() == 1);
      SwingUtilities.invokeAndWait(
          () -> button(first(application, SearchMovieView.class), "View details").doClick());
      await(
          () -> named(application, "movieTitle", JLabel.class).getText().contains("Cloud Fixture"));
    }

    private static void saveMovie(JPanel application, boolean failWrite) throws Exception {
      await(() -> named(application, "saveMovieButton", JButton.class).isEnabled());
      SwingUtilities.invokeAndWait(
          () -> named(application, "saveMovieButton", JButton.class).doClick());
      if (failWrite) {
        await(
            () ->
                named(application, "savedMovieStatus", JLabel.class)
                    .getText()
                    .contains(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE));
        SwingUtilities.invokeAndWait(
            () ->
                assertEquals(
                    "Save this movie",
                    named(application, "saveMovieButton", JButton.class).getText()));
      } else {
        await(
            () ->
                "Remove from saved"
                    .equals(named(application, "saveMovieButton", JButton.class).getText()));
      }
    }

    private static void submitWarning(JPanel application, boolean failWrite) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> named(application, "addTriggerWarningButton", JButton.class).doClick());
      final CommunityWarningsView community = first(application, CommunityWarningsView.class);
      SwingUtilities.invokeAndWait(
          () -> {
            for (JComboBox<?> choice : all(community, JComboBox.class)) {
              for (int index = 0; index < choice.getItemCount(); index++) {
                final Object item = choice.getItemAt(index);
                if (item instanceof TriggerCategory
                    && "violence".equals(((TriggerCategory) item).getName())) {
                  choice.setSelectedIndex(index);
                } else if (item == SeverityThreshold.HIGH) {
                  choice.setSelectedIndex(index);
                }
              }
            }
            for (JSpinner spinner : all(community, JSpinner.class)) {
              if ("End time seconds".equals(spinner.getAccessibleContext().getAccessibleName())) {
                spinner.setValue(10);
              }
            }
            all(community, JTextArea.class).stream()
                .filter(JTextArea::isEditable)
                .findFirst()
                .orElseThrow()
                .setText(DESCRIPTION);
            button(community, "Submit warning").doClick();
          });
      if (failWrite) {
        SwingUtilities.invokeAndWait(
            () -> {
              assertTrue(labels(community).contains("Unable to submit trigger warning."));
              assertTrue(
                  all(community, JTextArea.class).stream()
                      .filter(JTextArea::isEditable)
                      .anyMatch(area -> DESCRIPTION.equals(area.getText())));
            });
      } else {
        SwingUtilities.invokeAndWait(
            () -> {
              assertTrue(labels(community).contains("Trigger warning submitted successfully."));
              assertAuthorCannotReview(community);
              assertTrue(first(application, MovieMetadataPanel.class).isVisible());
            });
      }
    }

    /** Opens a stored report through the movie timeline without visiting a warnings list. */
    private static CommunityWarningsView openReportDetails(JPanel application) throws Exception {
      await(
          () ->
              all(first(application, view.TriggerTimelinePanel.class), JButton.class).stream()
                  .anyMatch(value -> "Expand reports".equals(value.getText())));
      SwingUtilities.invokeAndWait(
          () ->
              button(first(application, view.TriggerTimelinePanel.class), "Expand reports")
                  .doClick(0));
      await(
          () ->
              all(application, JButton.class).stream()
                  .anyMatch(value -> "View report details".equals(value.getText())));
      SwingUtilities.invokeAndWait(() -> button(application, "View report details").doClick(0));
      assertFalse(first(application, MovieMetadataPanel.class).isVisible());
      return first(application, CommunityWarningsView.class);
    }

    /** The in-page review form is present, but an author can never submit a review of their own. */
    private static void assertAuthorCannotReview(CommunityWarningsView view) {
      assertTrue(
          all(view, JButton.class).stream()
              .filter(value -> value.getText().equals("Submit review"))
              .noneMatch(JButton::isEnabled));
    }

    private static void signOut(JPanel application) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> button(first(application, ProfileOverviewView.class), "Sign Out").doClick());
      await(() -> first(application, LoginView.class).isVisible());
      SwingUtilities.invokeAndWait(
          () -> {
            button(first(application, LoginView.class), "Explore").doClick();
            button(first(application, SearchMovieView.class), "My Profile").doClick();
            assertTrue(first(application, LoginView.class).isVisible());
          });
    }
  }

  private static void await(BooleanSupplier condition) throws Exception {
    final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
    final AtomicBoolean ready = new AtomicBoolean();
    while (System.nanoTime() < deadline) {
      SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
      if (ready.get()) {
        return;
      }
      Thread.sleep(20);
    }
    fail("The application did not publish the expected cloud storage result.");
  }

  private static JButton button(Container parent, String text) {
    return all(parent, JButton.class).stream()
        .filter(value -> text.equals(value.getText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing button: " + text));
  }

  private static <T extends Component> T first(Container parent, Class<T> type) {
    final List<T> values = all(parent, type);
    assertFalse(values.isEmpty(), "Missing component: " + type.getSimpleName());
    return values.get(0);
  }

  private static <T extends Component> T named(Container parent, String name, Class<T> type) {
    return all(parent, type).stream()
        .filter(value -> name.equals(value.getName()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing component: " + name));
  }

  private static List<String> labels(Container parent) {
    return all(parent, JLabel.class).stream().map(JLabel::getText).collect(Collectors.toList());
  }

  private static List<String> texts(Container parent) {
    return all(parent, JTextArea.class).stream()
        .map(JTextArea::getText)
        .collect(Collectors.toList());
  }

  private static <T extends Component> List<T> all(Container parent, Class<T> type) {
    final List<T> values = new ArrayList<>();
    for (Component child : parent.getComponents()) {
      if (type.isInstance(child)) {
        values.add(type.cast(child));
      }
      if (child instanceof Container) {
        values.addAll(all((Container) child, type));
      }
    }
    return values;
  }
}
