package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.supabase.SupabaseAuthDataAccessObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.movie.InMemoryMovieDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.movie.Movie;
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
import view.CommunityWarningsView;
import view.LoginView;
import view.MovieCardPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;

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

  @Test
  void guestSearchAndFailedLoginRecoverWithoutLeakingAccountState() throws Exception {
    runScenario("guest-login-recovery");
    assertNullFixtureFailure();
    assertEquals(1, logouts.get());
  }

  private void runScenario(String name) throws Exception {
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
    command.environment().put("SUPABASE_KEY", "sb_publishable_fixture");
    command.environment().put("SUPABASE_PUBLISHABLE_KEY", "sb_publishable_fixture");
    final Process child = command.start();
    try {
      assertTrue(
          child.waitFor(45, TimeUnit.SECONDS), "Cloud application scenario timed out: " + name);
      assertNullFixtureFailure();
      assertEquals(0, child.exitValue(), () -> readLog(log));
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
      final JSONObject body = text.isBlank() ? new JSONObject() : new JSONObject(text);
      final Map<String, String> query = query(exchange.getRequestURI());
      if ("/rest/v1/rpc/get_login_email".equals(path)) {
        final String username = body.getString("p_username");
        assertTrue(List.of("Alice", "Bob").contains(username));
        respond(exchange, 200, JSONObject.quote(username.toLowerCase() + "@users.invalid"));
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
        assertEquals("eq." + owner(exchange), query.get("user_id"));
        respond(exchange, 200, "[]");
      } else if ("/rest/v1/movie_saved_items".equals(path)) {
        savedRequest(exchange, body, query);
      } else if ("/rest/v1/community_trigger_categories".equals(path)) {
        owner(exchange);
        final JSONArray categories = new JSONArray();
        for (String name : List.of("death", "guns", "self_harm", "substance_use")) {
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
      } else if ("/rest/v1/community_trigger_warnings".equals(path)
          || "/rest/v1/community_warning_display".equals(path)) {
        warningRequest(exchange, body, query);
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
        rows.remove(MOVIE_ID);
        respond(exchange, 204, "");
        break;
      default:
        throw new AssertionError("Unexpected saved-movie operation.");
    }
  }

  private void warningRequest(HttpExchange exchange, JSONObject body, Map<String, String> query)
      throws IOException {
    final String owner = owner(exchange);
    if ("POST".equals(exchange.getRequestMethod())) {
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
        if ("guest-login-recovery".equals(args[0])) {
          guestLoginRecovery(application);
          System.exit(0);
          return;
        }
        final boolean bob = "bob-view-warning".equals(args[0]);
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
            SwingUtilities.invokeAndWait(
                () -> named(application, "communityWarningsButton", JButton.class).doClick());
            final CommunityWarningsView community = first(application, CommunityWarningsView.class);
            assertTrue(all(community, JList.class).get(0).getModel().getSize() == 1);
            assertTrue(texts(community).stream().anyMatch(value -> value.contains(DESCRIPTION)));
            SwingUtilities.invokeAndWait(() -> {
              button(community, "View warning details").doClick(0);
              final JButton submit = button(community, "Submit review");
              final javax.swing.JRadioButton severity = all(community, javax.swing.JRadioButton.class)
                  .stream().filter(option -> "Severity: Inaccurate".equals(
                      option.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
              assertFalse(submit.isEnabled());
              severity.doClick(0);
              assertTrue(submit.isEnabled());
              submit.doClick(0);
              assertTrue(labels(community).contains("Review submitted. Severity: Inaccurate"));
              severity.doClick(0);
              submit.doClick(0);
              assertTrue(labels(community).contains("You have already reviewed this warning."));
              final JButton like = button(community, "Like warning");
              like.doClick(0);
              assertFalse(like.isEnabled());
              assertTrue(labels(community).contains("Liked."));
            });
          } else {
            submitWarning(application, "write-failures".equals(args[0]));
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

    private static JPanel buildApplication() {
      final Movie movie =
          new Movie(
              MOVIE_ID,
              "Cloud Fixture",
              2024,
              null,
              List.of("Drama"),
              7.5,
              "Fixture metadata already loaded by the movie use case.");
      final MovieApiFactory provider =
          new MovieApiFactory(new InMemoryMovieDataAccessObject(List.of(movie)), id -> movie);
      return new AppBuilder(provider)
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
      SwingUtilities.invokeAndWait(() -> {
        named(application, "movieSearchQuery", JTextField.class).setText("Missing movie");
        named(application, "movieSearchButton", JButton.class).doClick();
      });
      await(() -> all(searchView, JLabel.class).stream()
          .anyMatch(label -> "No movies were found for \"Missing movie\".".equals(label.getText())));
      SwingUtilities.invokeAndWait(() -> {
        named(application, "movieSearchQuery", JTextField.class).setText("Cloud Fixture");
        named(application, "movieSearchButton", JButton.class).doClick();
      });
      await(() -> all(searchView, MovieCardPanel.class).size() == 1);
      SwingUtilities.invokeAndWait(() -> button(searchView, "My Profile").doClick());
      await(loginView::isVisible);
      SwingUtilities.invokeAndWait(() -> {
        first(loginView, JTextField.class).setText("Alice");
        first(loginView, JPasswordField.class).setText("wrong-password");
        button(loginView, "Log In").doClick();
      });
      await(() -> all(loginView, JLabel.class).stream()
          .anyMatch(label -> SupabaseAuthDataAccessObject.INCORRECT_CREDENTIALS
              .equals(label.getText())));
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
      await(() -> named(application, "saveMovieButton", JButton.class).isEnabled());
    }

    private static void saveMovie(JPanel application, boolean failWrite) throws Exception {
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
              final JList<?> list = first(community, JList.class);
              assertEquals(1, list.getModel().getSize());
              assertEquals(
                  DESCRIPTION, ((TriggerWarning) list.getModel().getElementAt(0)).getDescription());
              button(community.getParent().getParent(), "Back to movie details").doClick();
              named(application, "communityWarningsButton", JButton.class).doClick();
              assertEquals(
                  1,
                  first(first(application, CommunityWarningsView.class), JList.class)
                      .getModel()
                      .getSize());
            });
      }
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
