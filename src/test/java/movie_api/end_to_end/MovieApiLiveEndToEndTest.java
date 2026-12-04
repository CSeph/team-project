package movie_api.end_to_end;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import app.MovieApiFactory;
import data_access.account.FileUserDataAccessObject;
import data_access.account.TriggerPreferencesAdapter;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.account.User;
import entity.account.UserFactory;
import interface_adapter.movie_api.MovieJsonOutput;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.account.TriggerPreferencesDataAccessInterface;
import use_case.account.change_password.ChangePasswordInputData;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.change_password.ChangePasswordOutputData;
import use_case.account.login.LoginInputData;
import use_case.account.login.LoginInteractor;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.login.LoginOutputData;
import view.MovieMetadataPanel;

/**
 * Opt-in live API plus real on-disk account/preferences round trip; never writes project user data.
 */
class MovieApiLiveEndToEndTest {
  @TempDir Path directory;

  /**
   * Scenario: an opted-in live search and details selection round-trip account edits using
   * temporary files and the configured movie backend.
   *
   * <ul>
   *   <li>Input: explicit live-test opt-in, configured movie backend, and temporary account files.
   *   <li>Action: search the real provider, display details, and persist/reload login, password,
   *       and preference edits.
   *   <li>Output: native API output matches the panel and account data survives reloads without
   *       affecting another user.
   * </ul>
   */
  @Test
  void realApiSelectionAndLoginPreferencePasswordPersistenceWorkTogether() throws Exception {
    assumeTrue(
        "true".equalsIgnoreCase(System.getenv("DDD_LIVE_TEST")),
        "Set DDD_LIVE_TEST=true for live E2E with the configured movie API.");
    final MovieApiFactory factory = MovieApiFactory.fromConfiguration();
    final MovieJsonOutput output = factory.jsonOutput();
    final JSONArray found = output.search("Old Yeller").getJSONArray("items");
    assertFalse(found.isEmpty());
    final JSONObject searchMovie = found.getJSONObject(0);
    final String id = searchMovie.get("id").toString();
    final JSONObject movie = output.details(id);
    assertEquals(searchMovie.getString("name"), movie.getString("name"));
    assertEquals(id, movie.get("id").toString());
    assertTrue(movie.has("overview"));
    assertTrue(movie.has("topicItemStats"));
    assertTrue(
        movie.get("ratings") instanceof JSONArray,
        "Live report endpoint must succeed for this end-to-end test.");
    verifyLivePanel(factory, id, movie);
    final JSONArray topics = movie.getJSONArray("topicItemStats");
    assertFalse(topics.isEmpty());
    final JSONObject topic = topics.getJSONObject(0);
    // The API retains all native topics; account settings retain main's supported categories.
    assertTrue(topic.has("topicId"));
    final String categoryId = "clowns";
    final TriggerCategory category = new TriggerCategory(categoryId, "Clowns");
    final TriggerPreference preference =
        new TriggerPreference(category, SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    preference.selected();
    final UserFactory users = new UserFactory();
    final Path file = directory.resolve("users.csv");
    final FileUserDataAccessObject first = new FileUserDataAccessObject(file.toString(), users);
    first.save(new User("live-demo-user", "test-original-password"));
    first.save(new User("separate-user", "test-other-password"));
    final TriggerPreferencesDataAccessInterface preferences = new TriggerPreferencesAdapter(first);
    preferences.addPreference("live-demo-user", preference);
    assertTrue(Files.size(file) > 0);

    final FileUserDataAccessObject reopened = new FileUserDataAccessObject(file.toString(), users);
    assertEquals("live-demo-user", login(reopened, "test-original-password"));
    final TriggerPreferencesDataAccessInterface reopenedPreferences =
        new TriggerPreferencesAdapter(reopened);
    final TriggerPreference saved = reopenedPreferences.getPreferences("live-demo-user").get(0);
    assertEquals(categoryId, saved.getCategory().getName());
    assertEquals(SeverityThreshold.MEDIUM, saved.getSeverityThreshold());
    assertEquals(WarningResponse.SHOW_WARNING, saved.getWarningResponse());
    assertTrue(saved.isSelected());
    assertTrue(reopenedPreferences.getPreferences("separate-user").isEmpty());
    final AtomicReference<String> passwordChanged = new AtomicReference<>();
    new ChangePasswordInteractor(
            reopened,
            new ChangePasswordOutputBoundary() {
              @Override
              public void prepareSuccessView(ChangePasswordOutputData data) {
                passwordChanged.set(data.getUsername());
              }

              @Override
              public void prepareFailView(String message) {
                fail(message);
              }
            },
            users)
        .execute(new ChangePasswordInputData("test-updated-password", "live-demo-user"));
    assertEquals("live-demo-user", passwordChanged.get());
    final FileUserDataAccessObject afterPassword =
        new FileUserDataAccessObject(file.toString(), users);
    assertEquals("live-demo-user", login(afterPassword, "test-updated-password"));
    assertEquals(
        categoryId,
        new TriggerPreferencesAdapter(afterPassword)
            .getPreferences("live-demo-user")
            .get(0)
            .getCategory()
            .getName());
    new TriggerPreferencesAdapter(afterPassword).removePreference("live-demo-user", category);
    assertTrue(
        new TriggerPreferencesAdapter(new FileUserDataAccessObject(file.toString(), users))
            .getPreferences("live-demo-user")
            .isEmpty());
    new TriggerPreferencesAdapter(afterPassword)
        .savePreferences("live-demo-user", List.of(preference));
    new TriggerPreferencesAdapter(afterPassword).savePreferences("live-demo-user", List.of());
    assertTrue(
        new TriggerPreferencesAdapter(new FileUserDataAccessObject(file.toString(), users))
            .getPreferences("live-demo-user")
            .isEmpty());
  }

  private static void verifyLivePanel(MovieApiFactory factory, String id, JSONObject expected)
      throws Exception {
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    try {
      final MovieMetadataViewModel model = new MovieMetadataViewModel();
      final CountDownLatch completed = new CountDownLatch(1);
      final AtomicReference<MovieMetadataPanel> panel = new AtomicReference<>();
      SwingUtilities.invokeAndWait(
          () -> {
            model.addListener(
                () -> {
                  if (!model.isLoading()
                      && (model.getMovie() != null || model.getErrorMessage() != null)) {
                    completed.countDown();
                  }
                });
            final MovieMetadataController controller =
                new MovieMetadataController(
                    factory::details, model, worker, SwingUtilities::invokeLater);
            panel.set(new MovieMetadataPanel(model, controller));
            panel.get().showMovie(id);
          });
      assertTrue(completed.await(40, TimeUnit.SECONDS), "Live panel retrieval did not finish.");
      SwingUtilities.invokeAndWait(
          () -> {
            assertNull(
                model.getErrorMessage(), "Panel retrieval failed: " + model.getErrorMessage());
            assertEquals(id, model.getMovie().getId());
            assertEquals("available", model.getMovie().getWarningFetchStatus());
            final JLabel title = (JLabel) component(panel.get(), "movieTitle");
            final JTextArea description = (JTextArea) component(panel.get(), "description");
            assertTrue(title.getText().contains(expected.getString("name")));
            assertEquals(expected.getString("overview"), description.getText());
            assertFalse(description.getText().isBlank());
          });
    } finally {
      worker.shutdownNow();
    }
  }

  private static Component component(Container parent, String name) {
    for (Component child : parent.getComponents()) {
      if (name.equals(child.getName())) {
        return child;
      }
      if (child instanceof Container) {
        final Component found = component((Container) child, name);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static String login(FileUserDataAccessObject accounts, String password) {
    final AtomicReference<String> name = new AtomicReference<>();
    new LoginInteractor(
            accounts,
            new LoginOutputBoundary() {
              @Override
              public void prepareSuccessView(LoginOutputData data) {
                name.set(data.getUsername());
              }

              @Override
              public void prepareFailView(String message) {
                fail(message);
              }

              @Override
              public void switchToSignupView() {
                fail("Unexpected signup navigation");
              }

              @Override
              public void switchToSearchMovieView() {
                fail("Unexpected guest navigation");
              }
            })
        .execute(new LoginInputData("live-demo-user", password));
    return name.get();
  }
}
