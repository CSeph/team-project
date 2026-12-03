package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMoviePresenter;
import interface_adapter.search_movie.SearchMovieViewModel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.search_movie.MovieResult;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInputData;
import use_case.search_movie.SearchMovieOutputData;

/**
 * Scenarios preventing previous-account search controls and callbacks leaking into a new session.
 */
class SearchSessionResetTest {
  /**
   * Scenario: Alice leaves a query, filters, results, and an error in the existing screen;
   * resetting for Bob clears every presentation field without issuing another provider request.
   *
   * <ul>
   *   <li>Input: Alice's typed query, selected filters, stored cards, error text, and a counting
   *       controller.
   *   <li>Action: Invoke the search-view reset that movie composition uses when the session
   *       changes.
   *   <li>Output: Assertions verify empty state, default filters and prompt, with no additional
   *       provider calls.
   * </ul>
   */
  @Test
  void accountResetClearsQueryFiltersResultsAndErrorsWithoutSearching() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SearchMovieViewModel model = new SearchMovieViewModel();
          final SearchMovieView view = new SearchMovieView(model);
          final AtomicInteger calls = new AtomicInteger();
          view.setSearchMovieController(countingController(calls));
          final SearchMoviePresenter presenter = new SearchMoviePresenter(model);
          presenter.prepareSuccessView(
              new SearchMovieOutputData(
                  "Alice title", List.of(new MovieResult("1", "Alice title", 2015, null, 7))));
          presenter.prepareFilterOptionsView(List.of("Thriller"));
          named(view, "movieSearchQuery", JTextField.class).setText("Alice's private query");
          for (JComboBox box : all(view, JComboBox.class)) {
            box.setSelectedIndex(1);
          }
          model.getState().setErrorMessage("Alice's previous error");
          model.notifyStateChanged();
          final int callsBeforeReset = calls.get();

          view.resetSearch();

          assertEquals(callsBeforeReset, calls.get());
          assertEmptySearch(view, model);
          for (JComboBox box : all(view, JComboBox.class)) {
            assertEquals(0, box.getSelectedIndex());
          }
          assertTrue(
              all(view, JLabel.class).stream()
                  .anyMatch(
                      label -> "Type a movie title and press Search.".equals(label.getText())));
          assertTrue(button(view, "Genres: Any ▾").isEnabled());
        });
  }

  /**
   * Scenario: Alice's provider work has not started when Bob's session resets the screen; executing
   * the old queue cannot restore Alice's query or results.
   *
   * <ul>
   *   <li>Input: Alice's search waiting on a deterministic worker queue.
   *   <li>Action: Reset for the next account, then execute the old worker and presentation queues.
   *   <li>Output: Assertions verify that cancelled work cannot restore the previous query or result
   *       cards.
   * </ul>
   */
  @Test
  void accountResetInvalidatesSearchStillQueuedOnWorker() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness();
          harness.search("Inception");
          harness.view.resetSearch();
          harness.worker.drain();
          harness.ui.drain();
          assertEmptySearch(harness.view, harness.model);
        });
  }

  /**
   * Scenario: Alice's request finishes before logout, but its result is waiting on the UI queue;
   * the new session remains empty when that callback finally runs.
   *
   * <ul>
   *   <li>Input: A completed Alice search whose success and genre callbacks are waiting on the UI
   *       queue.
   *   <li>Action: Reset the search session before draining those presentation callbacks.
   *   <li>Output: Assertions verify that the next session stays empty despite the late responses.
   * </ul>
   */
  @Test
  void accountResetInvalidatesResultsAlreadyQueuedForPresentation() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness();
          harness.search("Inception");
          harness.worker.drain();
          harness.view.resetSearch();
          harness.ui.drain();
          assertEmptySearch(harness.view, harness.model);
        });
  }

  /**
   * Scenario: Bob immediately types and submits his own query after the reset; Alice's older queued
   * work is discarded while Bob's new controls and results remain visible.
   *
   * <ul>
   *   <li>Input: Alice's older queued request and Bob's query submitted immediately after reset.
   *   <li>Action: Drain both worker and UI queues after the new query is submitted.
   *   <li>Output: Assertions verify that Bob's query and results win without being erased by old
   *       work.
   * </ul>
   */
  @Test
  void newSessionCanSearchImmediatelyAfterReset() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final Harness harness = new Harness();
          harness.search("Inception");
          harness.view.resetSearch();
          harness.search("Scream");
          harness.worker.drain();
          harness.ui.drain();
          assertEquals(
              "Scream", named(harness.view, "movieSearchQuery", JTextField.class).getText());
          assertEquals("Scream", harness.model.getState().getQuery());
          assertEquals(
              3, named(harness.view, "movieSearchResults", JPanel.class).getComponentCount());
          assertNull(harness.model.getState().getErrorMessage());
        });
  }

  /**
   * Scenario: an unwired embeddable search panel is reset repeatedly; it remains empty and does not
   * enable a rating filter that its provider deliberately disabled.
   *
   * <ul>
   *   <li>Input: An unwired embeddable search view with its unsupported rating filter disabled.
   *   <li>Action: Reset the standalone view twice without adding a controller or provider.
   *   <li>Output: Assertions verify empty search state and that the provider-specific disabled
   *       control stays disabled.
   * </ul>
   */
  @Test
  void standaloneResetIsRepeatableAndPreservesProviderCapabilities() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SearchMovieViewModel model = new SearchMovieViewModel();
          final SearchMovieView view = new SearchMovieView(model);
          view.setMovieRatingsAvailable(false);
          view.resetSearch();
          view.resetSearch();
          assertEmptySearch(view, model);
          assertFalse(all(view, JComboBox.class).get(1).isEnabled());
        });
  }

  private static void assertEmptySearch(SearchMovieView view, SearchMovieViewModel model) {
    assertEquals("", named(view, "movieSearchQuery", JTextField.class).getText());
    assertEquals(0, named(view, "movieSearchResults", JPanel.class).getComponentCount());
    assertEquals("", model.getState().getQuery());
    assertTrue(model.getState().getResults().isEmpty());
    assertTrue(model.getState().getAvailableGenres().isEmpty());
    assertNull(model.getState().getErrorMessage());
  }

  private static SearchMovieController countingController(AtomicInteger calls) {
    return new SearchMovieController(
        new SearchMovieInputBoundary() {
          @Override
          public void execute(SearchMovieInputData input) {
            calls.incrementAndGet();
          }

          @Override
          public void loadFilterOptions() {
            calls.incrementAndGet();
          }
        });
  }

  private static JButton button(Container root, String text) {
    return all(root, JButton.class).stream()
        .filter(button -> text.equals(button.getText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing button: " + text));
  }

  private static <T extends Component> T named(Container root, String name, Class<T> type) {
    return all(root, type).stream()
        .filter(component -> name.equals(component.getName()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing component: " + name));
  }

  private static <T extends Component> List<T> all(Container root, Class<T> type) {
    final List<T> values = new ArrayList<>();
    for (Component child : root.getComponents()) {
      if (type.isInstance(child)) {
        values.add(type.cast(child));
      }
      if (child instanceof Container) {
        values.addAll(all((Container) child, type));
      }
    }
    return values;
  }

  private static final class Harness {
    private final SearchMovieViewModel model = new SearchMovieViewModel();
    private final SearchMovieView view = new SearchMovieView(model);
    private final Queue worker = new Queue();
    private final Queue ui = new Queue();

    private Harness() {
      view.setSearchMovieController(
          new SearchMovieController(MovieApiFactory.sampleData()::search, model, worker, ui));
    }

    private void search(String query) {
      named(view, "movieSearchQuery", JTextField.class).setText(query);
      button(view, "Search").doClick();
    }
  }

  private static final class Queue implements Executor {
    private final List<Runnable> tasks = new ArrayList<>();

    @Override
    public void execute(Runnable command) {
      tasks.add(command);
    }

    private void drain() {
      while (!tasks.isEmpty()) {
        tasks.remove(0).run();
      }
    }
  }
}
