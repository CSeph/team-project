package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("integration")
class MovieFeatureIntegrationTest {
  /**
   * Checks behavior with the production movie facade with deterministic sample providers and Swing
   * panels.
   *
   * <ul>
   *   <li>Input: the production movie facade with deterministic sample providers and Swing panels.
   *   <li>Action: search Inception, open its details, return, then search a missing title.
   *   <li>Output: the details card and Back action work and stale result cards disappear.
   * </ul>
   */
  @Test
  void existingSearchPanelOpensReusableDetailsPanelAndNavigatesBack() throws Exception {
    final AtomicReference<JPanel> root = new AtomicReference<>();
    SwingUtilities.invokeAndWait(
        () -> {
          final java.awt.CardLayout cards = new java.awt.CardLayout();
          final JPanel panel = new JPanel(cards);
          final interface_adapter.search_movie.SearchMovieViewModel model =
              new interface_adapter.search_movie.SearchMovieViewModel();
          final view.SearchMovieView search = new view.SearchMovieView(model);
          panel.add(search, interface_adapter.search_movie.SearchMovieViewModel.VIEW_NAME);
          new MovieFeature(MovieApiFactory.sampleData())
              .install(panel, search, model, null, name -> cards.show(panel, name));
          root.set(panel);
          ((JTextField) named(panel, "movieSearchQuery")).setText("Inception");
          ((JButton) named(panel, "movieSearchButton")).doClick();
        });
    await(() -> button(root.get(), "View details") != null);
    SwingUtilities.invokeAndWait(() -> button(root.get(), "View details").doClick());
    await(() -> ((JLabel) named(root.get(), "movieTitle")).getText().contains("Inception"));
    SwingUtilities.invokeAndWait(
        () -> {
          assertTrue(named(root.get(), "movieMetadataPanel").isVisible());
          button(root.get(), "Back to search").doClick();
          assertFalse(named(root.get(), "movieMetadataPanel").isVisible());
          ((JTextField) named(root.get(), "movieSearchQuery")).setText("no-such-title-xyz");
          ((JButton) named(root.get(), "movieSearchButton")).doClick();
        });
    await(() -> button(root.get(), "View details") == null);
  }

  /**
   * Scenario: pending Save and profile Remove must share the parent's informational presenter.
   *
   * <ul>
   *   <li>Input: movie search/details, one existing profile card, and a pending-action callback.
   *   <li>Action: search and select a movie, click Save, then click Remove on the existing card.
   *   <li>Output: both actions report their unconnected status without altering the collection.
   * </ul>
   */
  @Test
  void pendingSaveAndProfileRemoveReportUnavailableWithoutChangingTheExistingCollection()
      throws Exception {
    final AtomicReference<JPanel> root = new AtomicReference<>();
    final AtomicReference<view.ProfileOverviewView> profile = new AtomicReference<>();
    final interface_adapter.profile_overview.ProfileOverviewViewModel profileModel =
        new interface_adapter.profile_overview.ProfileOverviewViewModel();
    final List<String> notices = new ArrayList<>();
    SwingUtilities.invokeAndWait(
        () -> {
          final java.awt.CardLayout cards = new java.awt.CardLayout();
          final JPanel panel = new JPanel(cards);
          final interface_adapter.search_movie.SearchMovieViewModel model =
              new interface_adapter.search_movie.SearchMovieViewModel();
          final view.SearchMovieView search = new view.SearchMovieView(model);
          profileModel.getState().setUsername("existing-user");
          profileModel
              .getState()
              .setSavedMovies(
                  List.of(
                      new use_case.search_movie.MovieResult("13", "Existing movie", 2001, "", 7)));
          profile.set(new view.ProfileOverviewView(profileModel));
          panel.add(search, interface_adapter.search_movie.SearchMovieViewModel.VIEW_NAME);
          new MovieFeature(MovieApiFactory.sampleData())
              .installPendingSavedMovies(
                  panel,
                  search,
                  model,
                  profile.get(),
                  name -> cards.show(panel, name),
                  notices::add);
          profileModel.notifyStateChanged();
          root.set(panel);
          ((JTextField) named(panel, "movieSearchQuery")).setText("Inception");
          ((JButton) named(panel, "movieSearchButton")).doClick();
        });
    await(() -> button(root.get(), "View details") != null);
    SwingUtilities.invokeAndWait(() -> button(root.get(), "View details").doClick());
    await(() -> ((JButton) named(root.get(), "saveMovieButton")).isEnabled());
    SwingUtilities.invokeAndWait(
        () -> {
          ((JButton) named(root.get(), "saveMovieButton")).doClick();
          button(profile.get(), "Remove").doClick();
          assertEquals(List.of("Saving movies", "Removing saved movies"), notices);
          assertEquals(1, profileModel.getState().getSavedMovies().size());
          assertEquals("13", profileModel.getState().getSavedMovies().get(0).getId());
          assertEquals(
              "Save this movie", ((JButton) named(root.get(), "saveMovieButton")).getText());
        });
  }

  private static void await(BooleanSupplier condition) throws Exception {
    final long end = System.nanoTime() + java.time.Duration.ofSeconds(8).toNanos();
    final java.util.concurrent.atomic.AtomicBoolean ready =
        new java.util.concurrent.atomic.AtomicBoolean();
    while (System.nanoTime() < end) {
      SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
      if (ready.get()) {
        return;
      }
      Thread.sleep(10);
    }
    fail("The movie feature did not publish the expected UI state within 8 seconds");
  }

  private static Component named(Container root, String name) {
    for (Component child : root.getComponents()) {
      if (name.equals(child.getName())) {
        return child;
      }
      if (child instanceof Container) {
        final Component nested = named((Container) child, name);
        if (nested != null) {
          return nested;
        }
      }
    }
    return null;
  }

  private static JButton button(Container root, String text) {
    for (Component child : root.getComponents()) {
      if (child instanceof JButton && text.equals(((JButton) child).getText())) {
        return (JButton) child;
      }
      if (child instanceof Container) {
        final JButton nested = button((Container) child, text);
        if (nested != null) {
          return nested;
        }
      }
    }
    return null;
  }
}
