package movie_api.end_to_end;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import app.MovieApiFactory;
import interface_adapter.movie_api.MovieJsonOutput;
import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import java.awt.Component;
import java.awt.Container;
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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import view.MovieMetadataPanel;

/**
 * Read-only live search and metadata checks; cloud persistence is tested with isolated fixtures.
 */
@Tag("live")
class MovieApiLiveEndToEndTest {
  /**
   * Scenario: a recipient uses the configured movie backend without a private provider key file.
   *
   * <ul>
   *   <li>Input: explicit DDD_LIVE_TEST=true opt-in and the application's configured movie backend.
   *   <li>Action: searches Minions, retrieves the selected native JSON, and loads its Swing panel.
   *   <li>Output: matching identities, title, and description prove the real provider path works;
   *       no account, preference, saved-movie, or other hosted record is created or modified.
   * </ul>
   */
  @Test
  void realApiSearchAndMetadataMatchTheReusablePanelWithoutWritingHostedData() throws Exception {
    assumeTrue(
        "true".equalsIgnoreCase(System.getenv("DDD_LIVE_TEST")),
        "Set DDD_LIVE_TEST=true for read-only live movie verification.");
    final MovieApiFactory factory = MovieApiFactory.fromConfiguration();
    final MovieJsonOutput output = factory.jsonOutput();
    final JSONArray found = output.search("Minions").getJSONArray("items");
    assertFalse(found.isEmpty());
    final JSONObject selected = found.getJSONObject(0);
    final String id = selected.get("id").toString();
    final JSONObject movie = output.details(id);
    assertEquals(id, movie.get("id").toString());
    assertEquals(selected.getString("name"), movie.getString("name"));
    assertFalse(movie.getString("name").isBlank());
    assertTrue(movie.has("overview"));
    assertTrue(movie.has("topicItemStats"));
    assertTrue(movie.has("ratings"));
    verifyLivePanel(factory, id, movie);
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
            final JLabel title = (JLabel) component(panel.get(), "movieTitle");
            final JTextArea description = (JTextArea) component(panel.get(), "description");
            assertTrue(title.getText().contains(expected.getString("name")));
            final String overview = expected.optString("overview", "");
            if (!overview.isBlank()) {
              assertEquals(overview, description.getText());
            }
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
}
