package app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.sun.net.httpserver.HttpServer;
import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.movie.DoesTheDogDieMovieDataAccessObject;
import entity.account.UserFactory;
import entity.movie.Movie;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.EditTriggerProfileView;
import view.LoginView;
import view.MovieCardPanel;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;
import view.SignupView;

/**
 * Runs the real Main composition in child JVMs whose working directories are temporary.
 *
 * <ul>
 *   <li>Input: synthetic accounts and either a loopback provider or the opt-in live provider.
 *   <li>Action: exercises unchanged account controls together with the movie feature.
 *   <li>Output: JUnit receives child exit status, HTTP requests, and assertion failures.
 * </ul>
 *
 * <p>SOLID: DIP injects movie ports while the existing account composition remains unchanged.
 * Pattern: Integration-test fixture using the production Builder and provider Adapter ports.
 */
class AppBuilderApiIntegrationTest {
  private static final String ITEM =
      "{\"id\":13605,\"name\":\"Minions\",\"releaseYear\":2015,\"itemTypeId\":15,"
          + "\"itemTypeName\":\"Movie\",\"genres\":[\"animation\"],\"posterImage\":null,"
          + "\"overview\":\"Minions seek a new master.\",\"topicItemStats\":[]}";
  private HttpServer server;
  private URI base;
  private volatile int searchStatus = 200;
  private volatile String searchResponse = "[" + ITEM + "]";
  private final List<URI> requests = new CopyOnWriteArrayList<>();
  @TempDir Path directory;

  @BeforeEach
  void startApi() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v3/items",
        exchange -> {
          requests.add(exchange.getRequestURI());
          final String path = exchange.getRequestURI().getPath();
          final boolean search = path.equals("/api/v3/items");
          final String response = search ? searchResponse : path.endsWith("/ratings") ? "[]" : ITEM;
          final byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
          try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(search ? searchStatus : 200, bytes.length);
            exchange.getResponseBody().write(bytes);
          } finally {
            exchange.close();
          }
        });
    server.start();
    base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v3/");
  }

  @AfterEach
  void stopApi() {
    server.stop(0);
  }

  /**
   * Scenario: a registered account signs in, retrieves API metadata, visits settings, cancels, and
   * logs out through the unchanged existing controls.
   *
   * <ul>
   *   <li>Input: A synthetic registered account, the existing Swing controls, and a loopback movie
   *       API.
   *   <li>Action: Log in, search Minions, open details, visit and cancel settings, then sign out.
   *   <li>Output: Assertions verify metadata, navigation, cleared login controls, and exactly three
   *       API calls.
   * </ul>
   */
  @Test
  void mainLoginSearchDetailsSettingsCancelAndLogoutPreserveAccountFlows() throws Exception {
    runScenario("account");
    assertEquals(3, requests.size());
    assertEquals("q=Minions", requests.get(0).getRawQuery());
    assertEquals("/api/v3/items/13605", requests.get(1).getPath());
    assertEquals("/api/v3/items/13605/ratings", requests.get(2).getPath());
  }

  /**
   * Scenario: a guest explores search and movie details without creating a session, then profile
   * access returns to login.
   *
   * <ul>
   *   <li>Input: A guest without a login session and the loopback provider fixture.
   *   <li>Action: Use Explore, search and open details, then request the profile.
   *   <li>Output: Assertions verify movie access without an account and profile navigation back to
   *       login.
   * </ul>
   */
  @Test
  void guestsCanExploreSearchAndReadDetailsWithoutCreatingAnAccount() throws Exception {
    runScenario("guest");
    assertEquals(3, requests.size());
  }

  /**
   * Scenario: a guest clicks Save before the account team's cloud connection is available.
   *
   * <ul>
   *   <li>Input: Guest Explore, a loopback movie, and another account's existing local collection.
   *   <li>Action: Open the movie details and click the pending Save action.
   *   <li>Output: The connection callback runs once, CSV bytes stay unchanged, and only the search
   *       and details retrievals call the API.
   * </ul>
   */
  @Test
  void guestSaveReportsPendingConnectionWithoutChangingExistingLocalMovies() throws Exception {
    runScenario("pending-guest-save");
    assertEquals(3, requests.size());
    assertEquals("90001", savedMovies("main-test-user").get(0).getId());
  }

  /**
   * Scenario: local CSV login does not enable saving before authenticated cloud sessions are wired.
   *
   * <ul>
   *   <li>Input: A logged-in synthetic account, loaded API details, and a seeded saved-movie CSV.
   *   <li>Action: Click Save in Main's default composition without selecting a ready saved store.
   *   <li>Output: The pending callback replaces persistence, preserves the file byte-for-byte, and
   *       causes no metadata refetch.
   * </ul>
   */
  @Test
  void localLoginSaveReportsPendingConnectionWithoutWritingOrRefetching() throws Exception {
    runScenario("pending-logged-save");
    assertEquals(3, requests.size());
    assertEquals("90001", savedMovies("main-test-user").get(0).getId());
  }

  /**
   * Scenario: an existing saved card remains readable while profile removal is not connected.
   *
   * <ul>
   *   <li>Input: A synthetic local account and a movie seeded before Main's composition starts.
   *   <li>Action: Open the profile and click Remove beneath View details.
   *   <li>Output: The pending removal callback runs once; the card and exact CSV bytes remain, and
   *       the profile action makes no movie-details API request.
   * </ul>
   */
  @Test
  void profileRemoveReportsPendingConnectionAndPreservesTheExistingSavedCard() throws Exception {
    runScenario("pending-profile-remove");
    assertEquals(1, requests.size());
    assertEquals("90001", savedMovies("main-test-user").get(0).getId());
  }

  /**
   * Scenario: signup creates and authenticates a new account, opens the existing profile, and
   * persists the account for reload.
   *
   * <ul>
   *   <li>Input: An isolated application directory and new username/password entries.
   *   <li>Action: Submit the original signup screen and reopen the shared account CSV.
   *   <li>Output: Assertions verify automatic login, the visible profile, and persisted
   *       credentials.
   * </ul>
   */
  @Test
  void signupStillCreatesTheAccountSessionAndOpensTheProfile() throws Exception {
    runScenario("signup");
    assertTrue(requests.isEmpty());
    final FileUserDataAccessObject reopened =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    assertNotNull(reopened.get("registered-user"));
    assertEquals("registered-password", reopened.get("registered-user").getPassword());
  }

  /**
   * Scenario: the provider rejects authentication with HTTP 401; the existing search panel displays
   * a safe actionable error and no sample results.
   *
   * <ul>
   *   <li>Input: A loopback search endpoint returning HTTP 401 with an invalid-key error object.
   *   <li>Action: Submit a search through the existing login and search controls.
   *   <li>Output: Assertions verify a safe authentication error, an empty result grid, and one API
   *       request.
   * </ul>
   */
  @Test
  void apiKeyRejectionReachesTheExistingSearchPanel() throws Exception {
    searchStatus = 401;
    searchResponse = "{\"error\":\"invalid_api_key\"}";
    runScenario("rejected");
    assertEquals(1, requests.size());
  }

  /**
   * Scenario: the API successfully returns an empty search array; the UI reports no matching movies
   * instead of substituting samples.
   *
   * <ul>
   *   <li>Input: A successful search response containing an empty JSON array.
   *   <li>Action: Submit the query through the composed application search screen.
   *   <li>Output: Assertions verify the not-found message, no substitute sample cards, and one
   *       request.
   * </ul>
   */
  @Test
  void emptyApiSearchShowsNotFoundWithoutUsingTheSampleCatalogue() throws Exception {
    searchResponse = "[]";
    runScenario("empty");
    assertEquals(1, requests.size());
  }

  /**
   * Scenario: an explicitly selected ready saved store supports detail and profile removals; disk
   * state follows the UI without extra save requests.
   *
   * <ul>
   *   <li>Input: One logged-in synthetic account, a loaded API movie, and an explicitly injected
   *       temporary saved-movie store.
   *   <li>Action: Save the movie and remove it through both the details page and the profile card.
   *   <li>Output: Assertions verify button order, synchronized membership, empty disk state, and
   *       request counts.
   * </ul>
   */
  @Test
  void savedMovieControlsRemoveFromDetailsAndFromTheExistingProfile() throws Exception {
    runScenario("saved-controls");
    assertEquals(7, requests.size(), "Only search and the three details visits call the API.");
    assertTrue(savedMovies("main-test-user").isEmpty());
  }

  /**
   * Scenario: an explicitly connected application saves a movie and another connected child JVM
   * reloads and removes it without redundant API fetches.
   *
   * <ul>
   *   <li>Input: An account and temporary ready-store files explicitly selected in two separate
   *       child JVMs.
   *   <li>Action: Save in the first application process, then reload and remove in the second.
   *   <li>Output: Assertions verify persistent membership and that saving adds no metadata API
   *       requests.
   * </ul>
   */
  @Test
  void savedMembershipSurvivesAnApplicationRestartWithoutAdditionalSaveRequests() throws Exception {
    runScenario("saved-create");
    assertEquals(3, requests.size(), "Saving already-loaded metadata must not call the API.");
    assertEquals("13605", savedMovies("main-test-user").get(0).getId());
    runScenario("saved-restart");
    assertEquals(6, requests.size(), "Each application session performs one search/details load.");
    assertTrue(savedMovies("main-test-user").isEmpty());
  }

  /**
   * Scenario: one account saves a movie and another signs in; the second collection remains empty
   * and cannot remove the first account’s entry.
   *
   * <ul>
   *   <li>Input: Two existing synthetic accounts, an explicitly selected ready store, and one movie
   *       saved only by the first account.
   *   <li>Action: Switch accounts through the existing logout/login controls and inspect both
   *       collections.
   *   <li>Output: Assertions verify that the second account remains empty and the first saved entry
   *       survives.
   * </ul>
   */
  @Test
  void savedCollectionsRemainSeparateWhenAnotherAccountLogsIn() throws Exception {
    runScenario("saved-isolation");
    assertEquals(6, requests.size());
    assertEquals(1, savedMovies("main-test-user").size());
    assertTrue(savedMovies("other-test-user").isEmpty());
  }

  /**
   * Scenario: the real settings UI renames an account with saved movies; profile refresh migrates
   * ownership and a new application process retains the collection.
   *
   * <ul>
   *   <li>Input: An explicitly selected ready store, an account with a saved movie, and the
   *       original account-settings screen.
   *   <li>Action: Edit the username, save settings, refresh the profile, and restart the child
   *       application.
   *   <li>Output: Assertions verify that the movie follows the new username and remains available
   *       after reload.
   * </ul>
   */
  @Test
  void editingTheUsernameThroughSettingsKeepsSavedMoviesAfterRestart() throws Exception {
    runScenario("saved-rename");
    assertEquals(3, requests.size());
    assertEquals("13605", savedMovies("renamed-user").get(0).getId());
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    assertNull(accounts.get("main-test-user"));
    runScenario("saved-renamed-restart");
    assertEquals(6, requests.size());
    assertEquals("13605", savedMovies("renamed-user").get(0).getId());
  }

  /**
   * Scenario: Alice searches, navigates within her account, and logs out before Bob logs in;
   * same-account navigation retains her work, while logout/login resets search without API calls.
   *
   * <ul>
   *   <li>Input: Alice and Bob sessions plus an existing query, draft text, and visible result
   *       cards.
   *   <li>Action: Navigate within Alice's account, sign out, sign Bob in, then submit Bob's own
   *       query.
   *   <li>Output: Assertions verify same-account retention, session cleanup, and only two submitted
   *       API requests.
   * </ul>
   */
  @Test
  void switchingFromAliceToBobResetsSearchBeforeBobSubmitsHisOwnQuery() throws Exception {
    runScenario("search-users");
    assertEquals(2, requests.size(), "Only Alice's and Bob's submitted searches call the API.");
  }

  /**
   * Scenario: a guest searches and then signs in; the authenticated account receives an empty
   * search field and grid before starting its own request.
   *
   * <ul>
   *   <li>Input: A guest search with visible results followed by valid account credentials.
   *   <li>Action: Open login from the guest profile action, sign in, then start an authenticated
   *       search.
   *   <li>Output: Assertions verify an empty field/grid before the new query and no API request
   *       caused by reset.
   * </ul>
   */
  @Test
  void signingInAfterGuestExplorationClearsTheGuestsSearch() throws Exception {
    runScenario("search-guest");
    assertEquals(2, requests.size(), "Resetting after sign-in does not issue another request.");
  }

  private List<Movie> savedMovies(String username) {
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    return new FileSavedMoviesDataAccessObject(
                directory.resolve("saved_movies.csv"), accounts::getCurrentUsername)
        .getSavedMovies(username);
  }

  /**
   * Scenario: an explicitly enabled live test reads real metadata while Main's Save action remains
   * pending until the account team connects authenticated cloud sessions.
   *
   * <ul>
   *   <li>Input: Explicitly enabled live API configuration and an isolated child application
   *       directory.
   *   <li>Action: Search the real provider, open its result, and click the pending Save action.
   *   <li>Output: Assertions verify actual metadata and the pending callback without creating a
   *       saved-movie CSV or using the loopback fixture.
   * </ul>
   */
  @Test
  void liveConfiguredApiFindsMinionsThroughTheSameMainComposition() throws Exception {
    assumeTrue(
        "true".equalsIgnoreCase(System.getenv("DDD_LIVE_TEST")),
        "Set DDD_LIVE_TEST=true to run the explicitly configured live API regression.");
    assertTrue(
        MovieSupabaseBackend.fromConfiguration().isPresent()
            || MovieApiFactory.resolveKey(System.getenv(), System.getProperties()) != null,
        "Configure a public Supabase backend or an explicit development credential.");
    runScenario("live");
    assertTrue(requests.isEmpty(), "The live scenario must not use the loopback fixture.");
  }

  /** Forks the application so main's relative account paths always resolve under TempDir. */
  private void runScenario(String scenario) throws Exception {
    final String classpath =
        java.util.Arrays.stream(
                System.getProperty(
                        "surefire.test.class.path", System.getProperty("java.class.path"))
                    .split(File.pathSeparator))
            .map(entry -> Path.of(entry).toAbsolutePath().toString())
            .collect(Collectors.joining(File.pathSeparator));
    final Path log = directory.resolve("application-scenario.log");
    final Process child =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.awt.headless=true",
                "-cp",
                classpath,
                Scenario.class.getName(),
                scenario,
                base.toString(),
                directory.toAbsolutePath().toString())
            .directory(directory.toFile())
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    try {
      assertTrue(
          child.waitFor(60, TimeUnit.SECONDS), "Application scenario timed out: " + scenario);
      assertEquals(0, child.exitValue(), () -> readLog(log));
    } finally {
      if (child.isAlive()) {
        child.destroyForcibly();
        child.waitFor(5, TimeUnit.SECONDS);
      }
    }
  }

  private static String readLog(Path log) {
    try {
      return Files.readString(log);
    } catch (IOException exception) {
      return "The child application log could not be read: " + exception;
    }
  }

  /** Child entry point exercising production Swing controls in its isolated working directory. */
  public static final class Scenario {
    private Scenario() {}

    /**
     * Runs one requested integration scenario and reports failure through the child exit status.
     *
     * <ul>
     *   <li>Input: the parent supplies scenario, provider URL, and temporary working directory.
     *   <li>Action: builds Main's account/movie composition and interacts with its controls.
     *   <li>Output: assertions and an exit status return to the parent JUnit test.
     * </ul>
     *
     * <p>SOLID: SRP confines this child to exercising the composed application. Pattern:
     * Integration-test fixture around the production Builder.
     *
     * @param args scenario, loopback provider URL, and temporary working directory
     */
    public static void main(String[] args) {
      try {
        assertEquals(Path.of(args[2]).toRealPath(), Path.of("").toRealPath());
        final UserFactory users = new UserFactory();
        final FileUserDataAccessObject seed = new FileUserDataAccessObject("users.csv", users);
        if (!"saved-renamed-restart".equals(args[0]) && !seed.existsByName("main-test-user")) {
          seed.save(users.create("main-test-user", "test-password"));
        }
        if (!seed.existsByName("other-test-user")) {
          seed.save(users.create("other-test-user", "test-password"));
        }
        if (args[0].startsWith("pending-")) {
          new FileSavedMoviesDataAccessObject(
                  Path.of("saved_movies.csv"), seed::getCurrentUsername)
              .saveMovie(
                  "main-test-user",
                  new Movie(
                      "90001",
                      "Existing Saved Movie",
                      2001,
                      null,
                      List.of("drama"),
                      Double.NaN,
                      "Saved before the application starts."));
        }
        final List<String> unavailableActions = new CopyOnWriteArrayList<>();
        final AtomicReference<AppBuilder> composition = new AtomicReference<>();
        final AtomicReference<JPanel> content = new AtomicReference<>();
        SwingUtilities.invokeAndWait(
            () -> {
              final AppBuilder builder =
                  new AppBuilder(
                      "live".equals(args[0])
                          ? MovieApiFactory.fromConfiguration()
                          : provider(args[1]),
                      unavailableActions::add);
              if (args[0].startsWith("saved-")) {
                builder.withSavedMovies(
                    new FileSavedMoviesDataAccessObject(
                        Path.of("saved_movies.csv"),
                        builder.userDataAccessObject::getCurrentUsername));
              }
              composition.set(builder);
              content.set(
                  builder
                      .addLoginView()
                      .addSignupView()
                      .addLoggedInView()
                      .addSearchMovieView()
                      .addProfileOverviewView()
                      .addSignupUseCase()
                      .addLoginUseCase()
                      .addChangePasswordUseCase()
                      .addSearchMovieUseCase()
                      .addProfileOverviewUseCase()
                      .addLogoutUseCase()
                      .addEditTriggerProfileView()
                      .addEditTriggerProfileUseCase()
                      .buildContent());
            });
        final AppBuilder builder = composition.get();
        final JPanel application = content.get();
        SwingUtilities.invokeAndWait(
            () -> assertTrue(first(application, LoginView.class).isVisible()));
        if ("signup".equals(args[0])) {
          signup(application, builder);
        } else {
          enterSearch(
              application,
              "guest".equals(args[0])
                  || "search-guest".equals(args[0])
                  || "pending-guest-save".equals(args[0]),
              "saved-renamed-restart".equals(args[0]) ? "renamed-user" : "main-test-user");
          if ("rejected".equals(args[0]) || "empty".equals(args[0])) {
            final String expected =
                "rejected".equals(args[0]) ? "rejected DDD_API_KEY" : "No movies";
            await(
                () ->
                    labels(first(application, SearchMovieView.class)).stream()
                        .anyMatch(text -> text.contains(expected)));
            SwingUtilities.invokeAndWait(
                () -> assertEquals(0, results(application).getComponentCount()));
          } else if (args[0].startsWith("search-")) {
            searchSessionScenario(application, builder, args[0]);
          } else if (args[0].startsWith("saved-")) {
            savedScenario(application, builder, args[0]);
          } else if (args[0].startsWith("pending-")) {
            pendingSavedScenario(application, builder, args[0], unavailableActions);
          } else {
            showDetailsAndReturn(application, "live".equals(args[0]), unavailableActions);
            if ("guest".equals(args[0])) {
              assertNull(builder.userDataAccessObject.getCurrentUsername());
              SwingUtilities.invokeAndWait(
                  () -> {
                    button(first(application, SearchMovieView.class), "My Profile").doClick();
                    assertTrue(first(application, LoginView.class).isVisible());
                  });
            } else if ("account".equals(args[0])) {
              preferencesAndLogout(application, builder);
            }
          }
        }
        System.out.println("Application scenario passed: " + args[0]);
        System.exit(0);
      } catch (Throwable failure) {
        failure.printStackTrace();
        System.exit(1);
      }
    }

    private static MovieApiFactory provider(String address) {
      final DoesTheDogDieMovieDataAccessObject api =
          new DoesTheDogDieMovieDataAccessObject(
              HttpClient.newHttpClient(), "test-key", URI.create(address), Duration.ofSeconds(2));
      return new MovieApiFactory(api, api);
    }

    /** Exercises session-driven search cleanup through the original login/logout controls. */
    private static void searchSessionScenario(
        JPanel application, AppBuilder builder, String scenario) throws Exception {
      await(() -> results(application).getComponentCount() == 1);
      final boolean guest = "search-guest".equals(scenario);
      SwingUtilities.invokeAndWait(
          () -> {
            final SearchMovieView search = first(application, SearchMovieView.class);
            named(search, "movieSearchQuery", JTextField.class).setText("Alice private draft");
            button(search, "My Profile").doClick();
            if (guest) {
              assertTrue(first(application, LoginView.class).isVisible());
              assertNull(builder.userDataAccessObject.getCurrentUsername());
            } else {
              final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
              assertTrue(profile.isVisible());
              assertEquals(
                  "Alice private draft",
                  named(search, "movieSearchQuery", JTextField.class).getText());
              button(profile, "← Back to search").doClick();
              assertTrue(search.isVisible());
              assertEquals(
                  "Alice private draft",
                  named(search, "movieSearchQuery", JTextField.class).getText());
              assertEquals(1, results(application).getComponentCount());
              button(search, "My Profile").doClick();
              button(profile, "Sign Out").doClick();
              assertNull(builder.userDataAccessObject.getCurrentUsername());
              assertEmptySearch(application);
            }
            final LoginView login = first(application, LoginView.class);
            assertTrue(login.isVisible());
            first(login, JTextField.class).setText(guest ? "main-test-user" : "other-test-user");
            first(login, JPasswordField.class).setText("test-password");
            button(login, "Log In").doClick();
            assertTrue(search.isVisible());
            assertEmptySearch(application);
            named(search, "movieSearchQuery", JTextField.class).setText("Minions");
            named(search, "movieSearchButton", JButton.class).doClick();
          });
      await(() -> results(application).getComponentCount() == 1);
      SwingUtilities.invokeAndWait(
          () -> {
            assertEquals(
                guest ? "main-test-user" : "other-test-user",
                builder.userDataAccessObject.getCurrentUsername());
            assertEquals(
                "Minions", named(application, "movieSearchQuery", JTextField.class).getText());
          });
    }

    private static void assertEmptySearch(JPanel application) {
      final SearchMovieView search = first(application, SearchMovieView.class);
      assertEquals("", named(search, "movieSearchQuery", JTextField.class).getText());
      assertEquals(0, results(application).getComponentCount());
      assertTrue(labels(search).contains("Type a movie title and press Search."));
      assertTrue(labels(search).stream().noneMatch(text -> text.contains("Alice private draft")));
    }

    private static void enterSearch(JPanel application, boolean guest) throws Exception {
      enterSearch(application, guest, "main-test-user");
    }

    private static void enterSearch(JPanel application, boolean guest, String username)
        throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            final LoginView login = first(application, LoginView.class);
            if (guest) {
              button(login, "Explore").doClick();
            } else {
              first(login, JTextField.class).setText(username);
              first(login, JPasswordField.class).setText("test-password");
              button(login, "Log In").doClick();
            }
            final SearchMovieView search = first(application, SearchMovieView.class);
            assertTrue(search.isVisible());
            named(search, "movieSearchQuery", JTextField.class).setText("Minions");
            named(search, "movieSearchButton", JButton.class).doClick();
          });
    }

    private static void showDetailsAndReturn(
        JPanel application, boolean live, List<String> unavailableActions) throws Exception {
      showDetails(application, live);
      if (live) {
        final Path savedFile = Path.of("saved_movies.csv");
        assertFalse(Files.exists(savedFile));
        awaitSavedButton(application, "Save this movie");
        changeSavedMovie(application);
        assertEquals(List.of("Saving movies"), unavailableActions);
        awaitSavedButton(application, "Save this movie");
        assertFalse(Files.exists(savedFile), "A pending Save must not create local storage.");
      }
      SwingUtilities.invokeAndWait(
          () -> {
            final MovieMetadataPanel metadata = first(application, MovieMetadataPanel.class);
            button(metadata, "Back to search").doClick();
            assertTrue(first(application, SearchMovieView.class).isVisible());
            assertFalse(metadata.isVisible());
          });
    }

    private static void showDetails(JPanel application, boolean live) throws Exception {
      await(() -> results(application).getComponentCount() > 0);
      SwingUtilities.invokeAndWait(
          () -> button(first(application, SearchMovieView.class), "View details").doClick());
      await(() -> named(application, "movieTitle", JLabel.class).getText().contains("Minions"));
      SwingUtilities.invokeAndWait(
          () -> {
            final MovieMetadataPanel metadata = first(application, MovieMetadataPanel.class);
            assertTrue(metadata.isVisible());
            assertFalse(named(metadata, "description", JTextArea.class).getText().isBlank());
            if (!live) {
              assertEquals(
                  "Minions seek a new master.",
                  named(metadata, "description", JTextArea.class).getText());
            }
            final String fields = named(metadata, "metadata", JTextArea.class).getText();
            assertTrue(fields.contains("Release Year: 2015"));
            assertTrue(fields.contains("Category: Movie"));
          });
    }

    /**
     * Exercises pending controls against a collection seeded before application composition.
     *
     * <ul>
     *   <li>Input: Main's default movie screens, a captured callback, and existing CSV bytes.
     *   <li>Action: Click Save as a guest/account or Remove from the existing profile card.
     *   <li>Output: The callback names the pending action and disk/cards remain unchanged.
     * </ul>
     *
     * @param application composed application panels
     * @param builder existing account composition
     * @param scenario requested guest, account, or profile scenario
     * @param unavailableActions captured not-connected callbacks
     * @throws Exception if Swing interaction or isolated file inspection fails
     */
    private static void pendingSavedScenario(
        JPanel application, AppBuilder builder, String scenario, List<String> unavailableActions)
        throws Exception {
      final Path savedFile = Path.of("saved_movies.csv");
      final byte[] before = Files.readAllBytes(savedFile);
      if ("pending-profile-remove".equals(scenario)) {
        await(() -> results(application).getComponentCount() == 1);
        SwingUtilities.invokeAndWait(
            () -> button(first(application, SearchMovieView.class), "My Profile").doClick());
        await(
            () ->
                all(first(application, ProfileOverviewView.class), MovieCardPanel.class).size()
                    == 1);
        SwingUtilities.invokeAndWait(
            () -> {
              final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
              assertTrue(profile.isVisible());
              final List<JButton> actions =
                  all(first(profile, MovieCardPanel.class), JButton.class);
              assertEquals(
                  List.of("View details", "Remove"),
                  actions.stream().map(JButton::getText).collect(Collectors.toList()));
              assertTrue(actions.get(1).getY() >= actions.get(0).getY());
              actions.get(1).doClick();
              assertEquals(1, all(profile, MovieCardPanel.class).size());
            });
        assertEquals(List.of("Removing saved movies"), unavailableActions);
      } else {
        showDetails(application, false);
        awaitSavedButton(application, "Save this movie");
        assertEquals(
            "pending-guest-save".equals(scenario) ? null : "main-test-user",
            builder.userDataAccessObject.getCurrentUsername());
        changeSavedMovie(application);
        assertEquals(List.of("Saving movies"), unavailableActions);
        awaitSavedButton(application, "Save this movie");
      }
      assertArrayEquals(
          before, Files.readAllBytes(savedFile), "Pending actions must not rewrite CSV.");
      assertEquals(1, savedOnDisk("main-test-user").size());
      assertTrue(savedOnDisk("other-test-user").isEmpty());
    }

    private static void savedScenario(JPanel application, AppBuilder builder, String scenario)
        throws Exception {
      showDetails(application, false);
      if ("saved-restart".equals(scenario) || "saved-renamed-restart".equals(scenario)) {
        awaitSavedButton(application, "Remove from saved");
        if ("saved-restart".equals(scenario)) {
          changeSavedMovie(application);
          awaitSavedButton(application, "Save this movie");
          showSavedProfile(application);
          awaitEmptySavedProfile(application);
          assertTrue(savedOnDisk("main-test-user").isEmpty());
        } else {
          assertEquals(1, savedOnDisk("renamed-user").size());
        }
        return;
      }

      awaitSavedButton(application, "Save this movie");
      changeSavedMovie(application);
      awaitSavedButton(application, "Remove from saved");
      assertEquals(1, savedOnDisk("main-test-user").size());
      if ("saved-create".equals(scenario)) {
        return;
      }
      showSavedProfile(application);
      await(
          () ->
              all(first(application, ProfileOverviewView.class), MovieCardPanel.class).size() == 1);

      if ("saved-isolation".equals(scenario)) {
        SwingUtilities.invokeAndWait(
            () -> button(first(application, ProfileOverviewView.class), "Sign Out").doClick());
        enterSearch(application, false, "other-test-user");
        showDetails(application, false);
        awaitSavedButton(application, "Save this movie");
        assertTrue(savedOnDisk("other-test-user").isEmpty());
        showSavedProfile(application);
        awaitEmptySavedProfile(application);
        assertEquals(1, savedOnDisk("main-test-user").size());
        return;
      }

      if ("saved-rename".equals(scenario)) {
        SwingUtilities.invokeAndWait(
            () -> {
              button(first(application, ProfileOverviewView.class), "Manage Preferences").doClick();
              final EditTriggerProfileView settings =
                  first(application, EditTriggerProfileView.class);
              assertTrue(settings.isVisible());
              first(settings, JTextField.class).setText("renamed-user");
              button(settings, "Save Changes").doClick();
            });
        await(
            () -> {
              final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
              return profile.isVisible()
                  && labels(profile).contains("My Profile — renamed-user")
                  && all(profile, MovieCardPanel.class).size() == 1;
            });
        assertEquals("renamed-user", builder.userDataAccessObject.getCurrentUsername());
        assertEquals(1, savedOnDisk("renamed-user").size());
        return;
      }

      assertEquals("saved-controls", scenario);
      SwingUtilities.invokeAndWait(
          () -> {
            final MovieCardPanel card =
                first(first(application, ProfileOverviewView.class), MovieCardPanel.class);
            final List<JButton> actions = all(card, JButton.class);
            assertEquals(
                List.of("View details", "Remove"),
                actions.stream().map(JButton::getText).collect(Collectors.toList()));
            assertTrue(actions.get(1).getY() >= actions.get(0).getY());
            actions.get(0).doClick();
          });
      awaitSavedButton(application, "Remove from saved");
      changeSavedMovie(application);
      awaitSavedButton(application, "Save this movie");
      assertTrue(savedOnDisk("main-test-user").isEmpty());
      showSavedProfile(application);
      awaitEmptySavedProfile(application);

      SwingUtilities.invokeAndWait(
          () ->
              button(first(application, ProfileOverviewView.class), "← Back to search").doClick());
      showDetails(application, false);
      awaitSavedButton(application, "Save this movie");
      changeSavedMovie(application);
      awaitSavedButton(application, "Remove from saved");
      showSavedProfile(application);
      await(
          () ->
              all(first(application, ProfileOverviewView.class), MovieCardPanel.class).size() == 1);
      SwingUtilities.invokeAndWait(
          () -> button(first(application, ProfileOverviewView.class), "Remove").doClick());
      awaitEmptySavedProfile(application);
      assertTrue(savedOnDisk("main-test-user").isEmpty());
    }

    private static List<Movie> savedOnDisk(String username) {
      final FileUserDataAccessObject accounts =
          new FileUserDataAccessObject("users.csv", new UserFactory());
      return new FileSavedMoviesDataAccessObject(
                  Path.of("saved_movies.csv"), accounts::getCurrentUsername)
          .getSavedMovies(username);
    }

    private static void awaitSavedButton(JPanel application, String text) throws Exception {
      await(
          () -> {
            final JButton action = named(application, "saveMovieButton", JButton.class);
            return action.isEnabled() && text.equals(action.getText());
          });
    }

    private static void changeSavedMovie(JPanel application) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> named(application, "saveMovieButton", JButton.class).doClick());
    }

    private static void showSavedProfile(JPanel application) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            button(first(application, MovieMetadataPanel.class), "Back to search").doClick();
            button(first(application, SearchMovieView.class), "My Profile").doClick();
          });
    }

    private static void awaitEmptySavedProfile(JPanel application) throws Exception {
      await(
          () -> {
            final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
            return profile.isVisible() && all(profile, MovieCardPanel.class).isEmpty();
          });
      SwingUtilities.invokeAndWait(
          () ->
              assertTrue(
                  labels(first(application, ProfileOverviewView.class))
                      .contains("You have not saved any movies yet.")));
    }

    private static void preferencesAndLogout(JPanel application, AppBuilder builder)
        throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            button(first(application, SearchMovieView.class), "My Profile").doClick();
            final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
            assertTrue(profile.isVisible());
            assertEquals("main-test-user", builder.userDataAccessObject.getCurrentUsername());
            button(profile, "Manage Preferences").doClick();
            final EditTriggerProfileView settings =
                first(application, EditTriggerProfileView.class);
            assertTrue(settings.isVisible());
            assertEquals("main-test-user", first(settings, JTextField.class).getText());
            button(settings, "Cancel").doClick();
            assertTrue(profile.isVisible());
            button(profile, "Sign Out").doClick();
            assertNull(builder.userDataAccessObject.getCurrentUsername());
            final LoginView login = first(application, LoginView.class);
            assertTrue(login.isVisible());
            assertEquals("", first(login, JTextField.class).getText());
            assertEquals(0, first(login, JPasswordField.class).getPassword().length);
          });
    }

    private static void signup(JPanel application, AppBuilder builder) throws Exception {
      SwingUtilities.invokeAndWait(
          () -> {
            button(first(application, LoginView.class), "Sign Up").doClick();
            final SignupView signup = first(application, SignupView.class);
            assertTrue(signup.isVisible());
            first(signup, JTextField.class).setText("registered-user");
            final List<JPasswordField> passwords = all(signup, JPasswordField.class);
            passwords.get(0).setText("registered-password");
            passwords.get(1).setText("registered-password");
            button(signup, "Sign up").doClick();
            assertTrue(first(application, ProfileOverviewView.class).isVisible());
            assertEquals("registered-user", builder.userDataAccessObject.getCurrentUsername());
            assertNotNull(builder.userDataAccessObject.get("registered-user"));
          });
    }
  }

  private static JPanel results(JPanel application) {
    return named(application, "movieSearchResults", JPanel.class);
  }

  private static void await(BooleanSupplier condition) throws Exception {
    final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(40);
    final AtomicBoolean ready = new AtomicBoolean();
    while (System.nanoTime() < deadline) {
      SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
      if (ready.get()) {
        return;
      }
      Thread.sleep(20);
    }
    fail("The application did not publish the expected movie/UI result within 40 seconds.");
  }

  private static JButton button(Container parent, String text) {
    for (JButton button : all(parent, JButton.class)) {
      if (text.equals(button.getText())) {
        return button;
      }
    }
    throw new AssertionError("Missing button: " + text);
  }

  private static List<String> labels(Container parent) {
    final List<String> result = new ArrayList<>();
    all(parent, JLabel.class).forEach(label -> result.add(label.getText()));
    return result;
  }

  private static <T extends Component> T first(Container parent, Class<T> type) {
    final List<T> found = all(parent, type);
    assertFalse(found.isEmpty(), "Missing component: " + type.getSimpleName());
    return found.get(0);
  }

  private static <T extends Component> T named(Container parent, String name, Class<T> type) {
    for (T value : all(parent, type)) {
      if (name.equals(value.getName())) {
        return value;
      }
    }
    throw new AssertionError("Missing named component: " + name);
  }

  private static <T extends Component> List<T> all(Container parent, Class<T> type) {
    final List<T> result = new ArrayList<>();
    for (Component child : parent.getComponents()) {
      if (type.isInstance(child)) {
        result.add(type.cast(child));
      }
      if (child instanceof Container) {
        result.addAll(all((Container) child, type));
      }
    }
    return result;
  }
}
