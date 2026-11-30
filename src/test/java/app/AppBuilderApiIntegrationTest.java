package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.sun.net.httpserver.HttpServer;
import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.movie.DoesTheDogDieMovieDataAccessObject;
import entity.account.UserFactory;
import interface_adapter.account.signup.SignupViewModel;
import java.awt.Component;
import java.awt.Container;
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
import view.LoginView;
import view.MovieCardPanel;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;
import view.SignupView;

/** Exercises the actual Main composition and existing Swing controls, without creating a frame. */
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

  @Test
  void mainLoginSearchSelectionAndBackUseTheApiThroughExistingPanels() throws Exception {
    final JPanel application = application(loopbackFactory());
    loginAndSearch(application, "Minions");
    await(() -> named(application, "movieSearchResults", JPanel.class).getComponentCount() == 1);
    SwingUtilities.invokeAndWait(
        () -> {
          final SearchMovieView search = first(application, SearchMovieView.class);
          assertTrue(search.isVisible());
          assertTrue(labels(search).stream().anyMatch(text -> text.contains("Minions")));
          assertTrue(labels(search).stream().anyMatch(text -> text.contains("2015")));
          button(search, "View details").doClick();
        });
    await(() -> named(application, "movieTitle", JLabel.class).getText().contains("Minions"));
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataPanel metadata = first(application, MovieMetadataPanel.class);
          assertTrue(metadata.isVisible());
          assertEquals(
              "Minions seek a new master.",
              named(metadata, "description", JTextArea.class).getText());
          assertTrue(
              named(metadata, "metadata", JTextArea.class)
                  .getText()
                  .contains("Release Year: 2015"));
          assertTrue(
              named(metadata, "metadata", JTextArea.class).getText().contains("Category: Movie"));
          button(metadata, "Back to search").doClick();
          assertTrue(first(application, SearchMovieView.class).isVisible());
          assertFalse(metadata.isVisible());
        });
    assertEquals(3, requests.size());
    assertEquals("q=Minions", requests.get(0).getRawQuery());
    assertEquals("/api/v3/items/13605", requests.get(1).getPath());
    assertEquals("/api/v3/items/13605/ratings", requests.get(2).getPath());
  }

  @Test
  void startupRetainsMissingAccountsSavedMoviesWithoutShowingThemInAnotherProfile()
      throws Exception {
    final Path savedFile = directory.resolve("saved_movies.csv");
    final String original =
        "username,movie_id,title,release_year,poster_url,genres,vote_average,overview\r\n"
            + "missing-account,13605,Minions,2015,,[],,Description\r\n";
    Files.writeString(savedFile, original);

    final JPanel application = application(loopbackFactory());
    SwingUtilities.invokeAndWait(
        () -> assertTrue(first(application, SignupView.class).isVisible()));
    assertTrue(requests.isEmpty(), "Opening saved storage must not require an API request.");
    assertEquals(original, Files.readString(savedFile));

    loginAndSearch(application, "Minions");
    await(() -> named(application, "movieSearchResults", JPanel.class).getComponentCount() == 1);
    SwingUtilities.invokeAndWait(
        () -> button(first(application, SearchMovieView.class), "My Profile").doClick());
    assertEmptySavedProfile(application);
    assertTrue(savedMovies().getSavedMovies("main-test-user").isEmpty());
    assertTrue(savedMovies().getSavedMovies("other-test-user").isEmpty());
    assertEquals(original, Files.readString(savedFile));
  }

  @Test
  void movieDetailsAndProfileEditTheSamePersistedSavedMovieCollection() throws Exception {
    final JPanel application = application(loopbackFactory());
    loginAndSearch(application, "Minions");
    openSearchResult(application);
    awaitSavedButton(application, "Save this movie");
    SwingUtilities.invokeAndWait(
        () -> named(application, "saveMovieButton", JButton.class).doClick());
    awaitSavedButton(application, "Remove from saved");
    assertEquals("13605", savedMovies().getSavedMovies("main-test-user").get(0).getId());
    assertTrue(savedMovies().getSavedMovies("other-test-user").isEmpty());
    assertEquals(3, requests.size(), "Saving uses loaded metadata, without another API call.");

    showProfile(application);
    SwingUtilities.invokeAndWait(
        () -> {
          final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
          assertTrue(profile.isVisible());
          final List<MovieCardPanel> cards = all(profile, MovieCardPanel.class);
          assertEquals(1, cards.size(), "The real collection replaces sample saved movies.");
          final List<JButton> actions = all(cards.get(0), JButton.class);
          assertEquals(2, actions.size());
          assertEquals("View details", actions.get(0).getText());
          assertEquals("Remove", actions.get(1).getText());
          assertTrue(labels(cards.get(0)).stream().anyMatch(text -> text.contains("Minions")));
          actions.get(0).doClick();
        });
    awaitSavedButton(application, "Remove from saved");
    SwingUtilities.invokeAndWait(
        () -> named(application, "saveMovieButton", JButton.class).doClick());
    awaitSavedButton(application, "Save this movie");
    assertTrue(savedMovies().getSavedMovies("main-test-user").isEmpty());
    showProfile(application);
    assertEmptySavedProfile(application);

    SwingUtilities.invokeAndWait(
        () -> button(first(application, ProfileOverviewView.class), "← Back to search").doClick());
    openSearchResult(application);
    awaitSavedButton(application, "Save this movie");
    SwingUtilities.invokeAndWait(
        () -> named(application, "saveMovieButton", JButton.class).doClick());
    awaitSavedButton(application, "Remove from saved");
    showProfile(application);
    SwingUtilities.invokeAndWait(
        () -> button(first(application, ProfileOverviewView.class), "Remove").doClick());
    await(() -> all(first(application, ProfileOverviewView.class), MovieCardPanel.class).isEmpty());
    assertEmptySavedProfile(application);
    assertTrue(savedMovies().getSavedMovies("main-test-user").isEmpty());
    assertTrue(savedMovies().getSavedMovies("other-test-user").isEmpty());
  }

  @Test
  void savedMoviesSurviveRestartAndRemainSpecificToTheLoggedInAccount() throws Exception {
    final JPanel firstRun = application(loopbackFactory());
    loginAndSearch(firstRun, "Minions");
    openSearchResult(firstRun);
    awaitSavedButton(firstRun, "Save this movie");
    SwingUtilities.invokeAndWait(() -> named(firstRun, "saveMovieButton", JButton.class).doClick());
    awaitSavedButton(firstRun, "Remove from saved");

    final JPanel restarted = application(loopbackFactory());
    loginAndSearch(restarted, "Minions");
    openSearchResult(restarted);
    awaitSavedButton(restarted, "Remove from saved");
    showProfile(restarted);
    SwingUtilities.invokeAndWait(
        () ->
            assertEquals(
                1, all(first(restarted, ProfileOverviewView.class), MovieCardPanel.class).size()));

    final JPanel otherAccount = application(loopbackFactory());
    loginAndSearch(otherAccount, "Minions", "other-test-user");
    openSearchResult(otherAccount);
    awaitSavedButton(otherAccount, "Save this movie");
    showProfile(otherAccount);
    assertEmptySavedProfile(otherAccount);
    assertEquals(1, savedMovies().getSavedMovies("main-test-user").size());
    assertTrue(savedMovies().getSavedMovies("other-test-user").isEmpty());
  }

  @Test
  void apiKeyRejectionReachesTheMainSearchPanelAsAnActionableFailure() throws Exception {
    searchStatus = 401;
    searchResponse = "{\"error\":\"invalid_api_key\"}";
    final JPanel application = application(loopbackFactory());
    loginAndSearch(application, "Minions");
    await(
        () ->
            labels(first(application, SearchMovieView.class)).stream()
                .anyMatch(text -> text.contains("rejected DDD_API_KEY")));
    SwingUtilities.invokeAndWait(
        () ->
            assertEquals(
                0, named(application, "movieSearchResults", JPanel.class).getComponentCount()));
    assertEquals(1, requests.size());
  }

  @Test
  void successfulEmptyApiSearchShowsNotFoundRatherThanSampleMovies() throws Exception {
    searchResponse = "[]";
    final JPanel application = application(loopbackFactory());
    loginAndSearch(application, "Minions");
    await(
        () ->
            labels(first(application, SearchMovieView.class)).stream()
                .anyMatch(
                    text -> text.contains("No movies were found") && text.contains("Minions")));
    SwingUtilities.invokeAndWait(
        () ->
            assertEquals(
                0, named(application, "movieSearchResults", JPanel.class).getComponentCount()));
    assertEquals(1, requests.size());
  }

  @Test
  void liveConfiguredApiFindsMinionsThroughTheSameMainLoginAndSearchChain() throws Exception {
    assumeTrue(
        "true".equalsIgnoreCase(System.getenv("DDD_LIVE_TEST")),
        "Set DDD_LIVE_TEST=true to use the locally configured API key for this regression.");
    assertNotNull(
        MovieApiFactory.resolveKey(System.getenv(), System.getProperties()),
        "Configure the live API key before explicitly enabling the live regression.");
    final JPanel application = application(null);
    loginAndSearch(application, "Minions");
    await(() -> named(application, "movieSearchResults", JPanel.class).getComponentCount() > 0);
    SwingUtilities.invokeAndWait(
        () -> {
          final SearchMovieView search = first(application, SearchMovieView.class);
          assertTrue(labels(search).stream().anyMatch(text -> text.contains("Minions")));
          assertTrue(labels(search).stream().anyMatch(text -> text.contains("2015")));
          button(search, "View details").doClick();
        });
    await(() -> named(application, "movieTitle", JLabel.class).getText().contains("Minions"));
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataPanel metadata = first(application, MovieMetadataPanel.class);
          assertTrue(metadata.isVisible());
          assertFalse(named(metadata, "description", JTextArea.class).getText().isBlank());
          assertTrue(
              named(metadata, "metadata", JTextArea.class)
                  .getText()
                  .contains("Release Year: 2015"));
          assertTrue(
              named(metadata, "metadata", JTextArea.class).getText().contains("Category: Movie"));
        });
    awaitSavedButton(application, "Save this movie");
    SwingUtilities.invokeAndWait(
        () -> named(application, "saveMovieButton", JButton.class).doClick());
    awaitSavedButton(application, "Remove from saved");
    final FileSavedMoviesDataAccessObject reopened = savedMovies();
    assertEquals(1, reopened.getSavedMovies("main-test-user").size());
    assertTrue(reopened.getSavedMovies("main-test-user").get(0).getTitle().contains("Minions"));
    assertTrue(reopened.getSavedMovies("other-test-user").isEmpty());
    assertTrue(requests.isEmpty(), "The live regression must not use the loopback fixture.");
  }

  private FileSavedMoviesDataAccessObject savedMovies() {
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    return new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts);
  }

  private static void openSearchResult(JPanel application) throws Exception {
    await(() -> named(application, "movieSearchResults", JPanel.class).getComponentCount() > 0);
    SwingUtilities.invokeAndWait(
        () -> button(first(application, SearchMovieView.class), "View details").doClick());
  }

  private static void awaitSavedButton(JPanel application, String text) throws Exception {
    await(
        () -> {
          final JButton save = named(application, "saveMovieButton", JButton.class);
          return save.isEnabled() && text.equals(save.getText());
        });
  }

  private static void showProfile(JPanel application) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          button(first(application, MovieMetadataPanel.class), "Back to search").doClick();
          button(first(application, SearchMovieView.class), "My Profile").doClick();
        });
  }

  private static void assertEmptySavedProfile(JPanel application) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ProfileOverviewView profile = first(application, ProfileOverviewView.class);
          assertTrue(profile.isVisible());
          assertTrue(all(profile, MovieCardPanel.class).isEmpty());
          assertTrue(labels(profile).contains("You have not saved any movies yet."));
        });
  }

  private MovieApiFactory loopbackFactory() {
    final DoesTheDogDieMovieDataAccessObject api =
        new DoesTheDogDieMovieDataAccessObject(
            HttpClient.newHttpClient(), "test-key", base, Duration.ofSeconds(2));
    return new MovieApiFactory(api, api);
  }

  private JPanel application(MovieApiFactory movies) throws Exception {
    final UserFactory users = new UserFactory();
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), users);
    accounts.save(users.create("main-test-user", "test-password"));
    accounts.save(users.create("other-test-user", "test-password"));
    final AtomicReference<JPanel> application = new AtomicReference<>();
    SwingUtilities.invokeAndWait(
        () -> {
          final AppBuilder builder =
              movies == null ? new AppBuilder(accounts) : new AppBuilder(movies, accounts);
          application.set(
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
                  .addMovieMetadataUseCase()
                  .buildContent());
        });
    return application.get();
  }

  private static void loginAndSearch(JPanel application, String query) throws Exception {
    loginAndSearch(application, query, "main-test-user");
  }

  private static void loginAndSearch(JPanel application, String query, String username)
      throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SignupView signup = first(application, SignupView.class);
          assertTrue(signup.isVisible());
          button(signup, SignupViewModel.TO_LOGIN_BUTTON_LABEL).doClick();
          final LoginView login = first(application, LoginView.class);
          assertTrue(login.isVisible());
          first(login, JTextField.class).setText(username);
          first(login, JPasswordField.class).setText("test-password");
          button(login, "log in").doClick();
          final SearchMovieView search = first(application, SearchMovieView.class);
          assertTrue(search.isVisible());
          named(search, "movieSearchQuery", JTextField.class).setText(query);
          named(search, "movieSearchButton", JButton.class).doClick();
        });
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
    fail("The Main application did not publish the expected API/UI outcome within 40 seconds.");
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
    final List<String> texts = new ArrayList<>();
    for (JLabel label : all(parent, JLabel.class)) {
      if (label.getText() != null) {
        texts.add(label.getText());
      }
    }
    return texts;
  }

  private static <T extends Component> T first(Container parent, Class<T> type) {
    final List<T> found = all(parent, type);
    assertFalse(found.isEmpty(), "Missing component of type " + type.getSimpleName());
    return found.get(0);
  }

  private static <T extends Component> T named(Container parent, String name, Class<T> type) {
    for (T component : all(parent, type)) {
      if (name.equals(component.getName())) {
        return component;
      }
    }
    throw new AssertionError("Missing named component: " + name);
  }

  private static <T extends Component> List<T> all(Container parent, Class<T> type) {
    final List<T> found = new ArrayList<>();
    for (Component child : parent.getComponents()) {
      if (type.isInstance(child)) {
        found.add(type.cast(child));
      }
      if (child instanceof Container) {
        found.addAll(all((Container) child, type));
      }
    }
    return found;
  }
}
