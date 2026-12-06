package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import interface_adapter.saved_movies.SavedMoviesController;
import interface_adapter.saved_movies.SavedMoviesViewModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.saved_movies.SavedMoviesInputBoundary;
import use_case.saved_movies.SavedMoviesOutputBoundary;
import use_case.saved_movies.SavedMoviesOutputData;
import use_case.search_movie.MovieResult;

/**
 * Documents saved-movie scenarios through the application boundaries and presentation controls.
 *
 * <ul>
 *   <li>Given: explicit account context and deterministic provider or UI fixtures.
 *   <li>When: the tested operation or failure is submitted through the production boundary.
 *   <li>Then: assertions verify account isolation, committed state, and safe presentation.
 * </ul>
 */
@Tag("integration")
class SavedMoviesViewIntegrationTest {
  /**
   * Scenario: an independently embedded metadata panel without a saved-movie controller.
   *
   * <ul>
   *   <li>Given: an independently embedded metadata panel without a saved-movie controller.
   *   <li>When: movie metadata is displayed.
   *   <li>Then: account saving remains hidden and disabled.
   * </ul>
   */
  @Test
  void standaloneMetadataPanelKeepsAccountSavingHidden() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel model = new MovieMetadataViewModel();
          final MovieMetadataPanel panel = new MovieMetadataPanel(model, id -> {});
          model.showMovie(movie("1"));
          final JButton button = saveButton(panel);
          assertFalse(button.isVisible());
          assertFalse(button.isEnabled());
        });
  }

  /**
   * Scenario: saving is pending while a selected movie can still be viewed without an account.
   *
   * <ul>
   *   <li>Input: a metadata panel with a pending-action callback and an unused saved controller.
   *   <li>Action: open the movie and click Save twice.
   *   <li>Output: only the callback runs; no membership lookup or write is attempted.
   * </ul>
   */
  @Test
  void pendingSavingInvokesOnlyThePlaceholderWithoutAccountOrStorageRequests() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness(Runnable::run);
          final AtomicInteger notices = new AtomicInteger();
          harness.panel.setSavingUnavailableAction(notices::incrementAndGet);
          harness.panel.showMovie("1");

          final JButton button = saveButton(harness.panel);
          assertTrue(button.isVisible());
          assertTrue(button.isEnabled());
          assertEquals("Save this movie", button.getText());
          button.doClick();
          button.doClick();

          assertEquals(2, notices.get());
          assertTrue(harness.calls.isEmpty());
          assertEquals("Save this movie", button.getText());
          assertEquals(
              " ",
              ((JLabel) MovieMetadataPanelIntegrationTest.named(harness.panel, "savedMovieStatus"))
                  .getText());
        });
  }

  /**
   * Scenario: a missing selected movie must keep the pending Save action disabled.
   *
   * <ul>
   *   <li>Input: metadata retrieval reports movienotfound and saving has a pending callback.
   *   <li>Action: open the missing movie and click its disabled Save button.
   *   <li>Output: the movie failure stays visible and no placeholder or storage action runs.
   * </ul>
   */
  @Test
  void missingMovieKeepsThePendingSaveDisabledAndDisplaysTheMetadataFailure() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final MovieMetadataViewModel metadata = new MovieMetadataViewModel();
          final AtomicInteger notices = new AtomicInteger();
          final MovieMetadataPanel panel =
              new MovieMetadataPanel(metadata, id -> metadata.showError("movienotfound"));
          panel.setSavingUnavailableAction(notices::incrementAndGet);
          panel.showMovie("missing");

          assertTrue(saveButton(panel).isVisible());
          assertFalse(saveButton(panel).isEnabled());
          saveButton(panel).doClick();
          assertEquals(0, notices.get());
          assertTrue(labels(panel).contains("movienotfound"));
        });
  }

  /**
   * Scenario: a details panel connected to the saved-movie boundaries.
   *
   * <ul>
   *   <li>Given: a details panel connected to the saved-movie boundaries.
   *   <li>When: a selected movie is saved and then removed through its button.
   *   <li>Then: the current immutable movie is submitted and the button label follows membership.
   * </ul>
   */
  @Test
  void detailsButtonLoadsStatusSavesAndRemovesTheDisplayedMovie() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness(Runnable::run);
          harness.panel.showMovie("1");
          final JButton button = saveButton(harness.panel);
          assertTrue(button.isVisible());
          assertTrue(button.isEnabled());
          assertEquals("Save this movie", button.getText());
          assertEquals(List.of("load:1"), harness.calls);
          button.doClick();
          assertSame(harness.metadata.getMovie(), harness.savedMovie);
          assertEquals("Remove from saved", button.getText());
          assertTrue(button.isEnabled());
          button.doClick();
          assertEquals("Save this movie", button.getText());
          assertEquals(List.of("load:1", "save:1", "remove:1"), harness.calls);
          final JPanel footer = (JPanel) button.getParent();
          assertSame(
              button, ((BorderLayout) footer.getLayout()).getLayoutComponent(BorderLayout.EAST));
        });
  }

  /**
   * Scenario: a selected movie with persistence work held in a worker queue.
   *
   * <ul>
   *   <li>Given: a selected movie with persistence work held in a worker queue.
   *   <li>When: Save is clicked repeatedly before the worker finishes.
   *   <li>Then: the button disables immediately and only one save request is submitted.
   * </ul>
   */
  @Test
  void pendingWriteDisablesRepeatedClicksUntilTheOutcomeArrives() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ArrayDeque<Runnable> work = new ArrayDeque<>();
          final Harness harness = new Harness(work::add);
          harness.panel.showMovie("1");
          assertFalse(saveButton(harness.panel).isEnabled());
          while (!work.isEmpty()) {
            work.remove().run();
          }
          final JButton button = saveButton(harness.panel);
          assertTrue(button.isEnabled());
          button.doClick();
          assertFalse(button.isEnabled());
          button.doClick();
          while (!work.isEmpty()) {
            work.remove().run();
          }
          assertEquals(List.of("load:1", "save:1"), harness.calls);
          assertEquals("Remove from saved", button.getText());
        });
  }

  /**
   * Scenario: saved status belonging to a previous selection.
   *
   * <ul>
   *   <li>Given: saved status belonging to a previous selection.
   *   <li>When: different or failed metadata replaces the displayed movie.
   *   <li>Then: saving stays disabled until membership matches valid current metadata.
   * </ul>
   */
  @Test
  void staleStatusCannotSaveAnotherMovieAndMissingDetailsDisableSaving() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness(Runnable::run);
          harness.panel.showMovie("1");
          harness.metadata.showMovie(movie("2"));
          assertFalse(saveButton(harness.panel).isEnabled());
          saveButton(harness.panel).doClick();
          assertEquals(List.of("load:1"), harness.calls);
          harness.saved.showSavedMovie(output("2", true));
          assertEquals("Remove from saved", saveButton(harness.panel).getText());
          assertTrue(saveButton(harness.panel).isEnabled());
          harness.metadata.beginLoading();
          assertFalse(saveButton(harness.panel).isEnabled());
          harness.metadata.showError("movienotfound");
          assertFalse(saveButton(harness.panel).isEnabled());
        });
  }

  /**
   * Scenario: a membership lookup failure or a later write failure with known membership.
   *
   * <ul>
   *   <li>Given: a membership lookup failure or a later write failure with known membership.
   *   <li>When: the details panel receives the corresponding error.
   *   <li>Then: unknown status stays disabled while a confirmed failed write can be retried.
   * </ul>
   */
  @Test
  void statusFailureStaysDisabledButFailedWriteCanBeRetried() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness(Runnable::run);
          harness.metadata.showMovie(movie("1"));
          harness.saved.beginLoading("1");
          harness.saved.showError("Please log in to save movies.");
          assertFalse(saveButton(harness.panel).isEnabled());
          assertTrue(
              ((JLabel) MovieMetadataPanelIntegrationTest.named(harness.panel, "savedMovieStatus"))
                  .getText()
                  .contains("Please log in to save movies."));
          harness.saved.showSavedMovie(output("1", false));
          harness.saved.beginUpdate("1");
          harness.saved.showError("Cannot save movies.");
          assertTrue(saveButton(harness.panel).isEnabled());
          assertEquals("Save this movie", saveButton(harness.panel).getText());
          saveButton(harness.panel).doClick();
          assertEquals("Remove from saved", saveButton(harness.panel).getText());
        });
  }

  /**
   * Scenario: a normal search card and an optionally removable saved card.
   *
   * <ul>
   *   <li>Given: a normal search card and an optionally removable saved card.
   *   <li>When: their action buttons are inspected and clicked.
   *   <li>Then: search navigation stays unchanged and Remove follows View details on saved cards.
   * </ul>
   */
  @Test
  void searchCardsRemainUnchangedWhileSavedCardsPutRemoveBelowDetails() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final AtomicReference<String> selected = new AtomicReference<>();
          final AtomicReference<String> removed = new AtomicReference<>();
          final MovieResult result = new MovieResult(movie("1"));
          final MovieCardPanel search = new MovieCardPanel(result, selected::set);
          assertEquals(1, buttons(search).size());
          final MovieCardPanel saved = new MovieCardPanel(result, selected::set, removed::set);
          final List<JButton> actions = buttons(saved);
          assertEquals(2, actions.size());
          assertEquals("View details", actions.get(0).getText());
          assertEquals("Remove", actions.get(1).getText());
          assertSame(actions.get(0).getParent(), actions.get(1).getParent());
          actions.get(0).doClick();
          actions.get(1).doClick();
          assertEquals("1", selected.get());
          assertEquals("1", removed.get());
          assertTrue(saved.getPreferredSize().height > search.getPreferredSize().height);
        });
  }

  /**
   * Scenario: a profile view without the optional movie-removal callback.
   *
   * <ul>
   *   <li>Given: a profile view without the optional movie-removal callback.
   *   <li>When: saved cards are rendered.
   *   <li>Then: the original details-only card controls remain unchanged.
   * </ul>
   */
  @Test
  void profileWithoutRemovalCallbackKeepsTheOriginalDetailsOnlyCards() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ProfileOverviewViewModel model = new ProfileOverviewViewModel();
          final ProfileOverviewView profile = new ProfileOverviewView(model);
          model.getState().setSavedMovies(List.of(new MovieResult(movie("1"))));
          model.notifyStateChanged();
          assertTrue(buttons(profile).stream().noneMatch(item -> "Remove".equals(item.getText())));
          assertNotNull(button(profile, "View details"));
        });
  }

  /**
   * Scenario: a profile connected to selection and removal callbacks.
   *
   * <ul>
   *   <li>Given: a profile connected to selection and removal callbacks.
   *   <li>When: a card is selected, removed, and refreshed with an empty collection.
   *   <li>Then: callbacks receive the provider identity and the removed card disappears.
   * </ul>
   */
  @Test
  void profileRemovalCallbackGetsMovieIdAndRefreshClearsTheRemovedCard() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ProfileOverviewViewModel model = new ProfileOverviewViewModel();
          final ProfileOverviewView profile = new ProfileOverviewView(model);
          final AtomicReference<String> selected = new AtomicReference<>();
          final AtomicReference<String> removed = new AtomicReference<>();
          profile.setMovieSelectedAction(selected::set);
          profile.setMovieRemovedAction(removed::set);
          model.getState().setSavedMovies(List.of(new MovieResult(movie("1"))));
          model.notifyStateChanged();
          button(profile, "View details").doClick();
          button(profile, "Remove").doClick();
          assertEquals("1", selected.get());
          assertEquals("1", removed.get());
          model.getState().setSavedMovies(List.of());
          model.notifyStateChanged();
          assertTrue(buttons(profile).stream().noneMatch(item -> "Remove".equals(item.getText())));
          assertTrue(labels(profile).contains(ProfileOverviewView.NO_SAVED_MOVIES));
        });
  }

  private static Movie movie(String id) {
    return new Movie(id, "Movie " + id, 2020, null, List.of("Comedy"), Double.NaN, "Description");
  }

  private static SavedMoviesOutputData output(String id, boolean saved) {
    return new SavedMoviesOutputData(
        "test-user", id, saved, saved ? List.of(movie(id)) : List.of());
  }

  private static JButton saveButton(MovieMetadataPanel panel) {
    final JButton result =
        (JButton) MovieMetadataPanelIntegrationTest.named(panel, "saveMovieButton");
    assertNotNull(result);
    return result;
  }

  private static JButton button(Container container, String text) {
    return buttons(container).stream()
        .filter(item -> text.equals(item.getText()))
        .findFirst()
        .orElseThrow();
  }

  private static List<JButton> buttons(Container root) {
    final List<JButton> result = new ArrayList<>();
    for (Component child : root.getComponents()) {
      if (child instanceof JButton) {
        result.add((JButton) child);
      } else if (child instanceof Container) {
        result.addAll(buttons((Container) child));
      }
    }
    return result;
  }

  private static String labels(Container root) {
    final StringBuilder result = new StringBuilder();
    for (Component child : root.getComponents()) {
      if (child instanceof JLabel) {
        result.append(((JLabel) child).getText());
      } else if (child instanceof Container) {
        result.append(labels((Container) child));
      }
    }
    return result.toString();
  }

  private static final class Harness {
    private final MovieMetadataViewModel metadata = new MovieMetadataViewModel();
    private final SavedMoviesViewModel saved = new SavedMoviesViewModel();
    private final List<String> calls = new ArrayList<>();
    private final MovieMetadataPanel panel =
        new MovieMetadataPanel(metadata, id -> metadata.showMovie(movie(id)));
    private Movie savedMovie;

    private Harness(Executor worker) {
      panel.setSavedMoviesController(
          new SavedMoviesController(
              this::useCase,
              saved,
              new ProfileOverviewViewModel(),
              () -> "test-user",
              worker,
              Runnable::run),
          saved);
    }

    private SavedMoviesInputBoundary useCase(SavedMoviesOutputBoundary presenter) {
      return new SavedMoviesInputBoundary() {
        @Override
        public void load(String username, String id) {
          calls.add("load:" + id);
          presenter.prepareSuccessView(output(id, savedMovie != null));
        }

        @Override
        public void save(String username, Movie movie) {
          calls.add("save:" + movie.getId());
          savedMovie = movie;
          presenter.prepareSuccessView(output(movie.getId(), true));
        }

        @Override
        public void remove(String username, String id) {
          calls.add("remove:" + id);
          savedMovie = null;
          presenter.prepareSuccessView(output(id, false));
        }
      };
    }
  }
}
