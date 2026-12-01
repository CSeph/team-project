package interface_adapter.search_movie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.search_movie.MovieResult;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInputData;
import use_case.search_movie.SearchMovieOutputBoundary;
import use_case.search_movie.SearchMovieOutputData;

/** Scenarios for search request translation, asynchronous ordering, and session cancellation. */
@Tag("unit")
class SearchMovieAdaptersTest {
  /**
   * Scenario: the legacy synchronous controller translates genre, year, and rating controls into
   * strategies while a plain title adds none.
   *
   * <ul>
   *   <li>Input: A capturing synchronous input boundary, title text, genre, year, and rating
   *       selections.
   *   <li>Action: Submit a filtered query followed by a plain title-only query.
   *   <li>Output: Assertions verify three translated filter strategies and no filters for the
   *       second request.
   * </ul>
   */
  @Test
  void existingControllerBuildsAllRequestedFilterStrategies() {
    final AtomicReference<SearchMovieInputData> captured = new AtomicReference<>();
    final SearchMovieController controller =
        new SearchMovieController(
            new SearchMovieInputBoundary() {
              @Override
              public void execute(SearchMovieInputData input) {
                captured.set(input);
              }

              @Override
              public void loadFilterOptions() {}
            });
    controller.execute("Inception", List.of("Action"), 2010, 8.0);
    assertEquals("Inception", captured.get().getQuery());
    assertEquals(3, captured.get().getFilters().size());
    controller.execute("Inception");
    assertTrue(captured.get().getFilters().isEmpty());
  }

  /**
   * Scenario: successive success, failure, and filter outcomes replace stale results and errors and
   * notify the view for each update.
   *
   * <ul>
   *   <li>Input: A view model with a recording observer and successive success, failure, and genre
   *       outcomes.
   *   <li>Action: Present each outcome using the existing search output adapter.
   *   <li>Output: Assertions verify stale state replacement and one observer notification per
   *       presentation.
   * </ul>
   */
  @Test
  void presenterClearsOldResultsAndErrorsInBothDirections() {
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final List<String> notices = new ArrayList<>();
    model.addListener(() -> notices.add("changed"));
    final SearchMoviePresenter presenter = new SearchMoviePresenter(model);
    presenter.prepareSuccessView(
        new SearchMovieOutputData(
            "test", List.of(new MovieResult("1", "test", 0, null, Double.NaN))));
    assertEquals(1, model.getState().getResults().size());
    presenter.prepareFailView("movienotfound");
    assertTrue(model.getState().getResults().isEmpty());
    presenter.prepareSuccessView(new SearchMovieOutputData("test", List.of()));
    assertNull(model.getState().getErrorMessage());
    presenter.prepareFilterOptionsView(List.of("Action"));
    assertEquals(List.of("Action"), model.getState().getAvailableGenres());
    assertEquals(4, notices.size());
  }

  /**
   * Scenario: a search is submitted without blocking the caller; provider work occurs on the worker
   * and presentation waits for the UI executor.
   *
   * <ul>
   *   <li>Input: A sample provider with separate deterministic worker and UI queues.
   *   <li>Action: Submit a search, drain the worker queue, then drain the presentation queue.
   *   <li>Output: Assertions verify that retrieval is deferred and results appear only on the UI
   *       executor.
   * </ul>
   */
  @Test
  void asyncSearchRunsOffCallerAndPublishesOnlyOnUiExecutor() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final SearchMovieController controller =
        new SearchMovieController(MovieApiFactory.sampleData()::search, model, worker, ui);
    controller.execute("Inception");
    assertEquals(1, worker.tasks.size());
    assertTrue(model.getState().getResults().isEmpty());
    worker.drain();
    assertTrue(model.getState().getResults().isEmpty());
    ui.drain();
    assertEquals("Inception", model.getState().getResults().get(0).getTitle());
    assertFalse(model.getState().getAvailableGenres().isEmpty());
  }

  /**
   * Scenario: two searches and an older filter request finish out of order; only the newest query
   * and its filter choices remain visible.
   *
   * <ul>
   *   <li>Input: An older filter request and two searches queued before any work completes.
   *   <li>Action: Complete the newest query first, then drain all older worker and UI callbacks.
   *   <li>Output: Assertions verify only the newest query, cards, and successful state remain
   *       visible.
   * </ul>
   */
  @Test
  void oldSearchAndOldFilterOptionsDoNotOverwriteNewRequest() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final SearchMovieController controller =
        new SearchMovieController(MovieApiFactory.sampleData()::search, model, worker, ui);
    controller.loadFilterOptions();
    controller.execute("missing");
    controller.execute("Scream");
    worker.tasks.remove(2).run();
    ui.drain();
    worker.drain();
    ui.drain();
    assertEquals("Scream", model.getState().getQuery());
    assertEquals(3, model.getState().getResults().size());
    assertNull(model.getState().getErrorMessage());
  }

  /**
   * Scenario: Alice's query and filter requests are still queued when her session ends; neither
   * reaches the provider after cancellation.
   *
   * <ul>
   *   <li>Input: A provider-factory counter and Alice's unstarted search/filter work.
   *   <li>Action: Cancel the session before draining the worker and UI queues.
   *   <li>Output: Assertions verify zero provider invocations for the cancelled requests.
   * </ul>
   */
  @Test
  void cancelledSessionSkipsQueuedSearchAndFilterProviderCalls() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final AtomicInteger calls = new AtomicInteger();
    final SearchMovieController controller =
        new SearchMovieController(
            output -> {
              calls.incrementAndGet();
              return MovieApiFactory.sampleData().search(output);
            },
            new SearchMovieViewModel(),
            worker,
            ui);
    controller.loadFilterOptions();
    controller.execute("Inception");
    controller.cancelPendingSearch();
    worker.drain();
    ui.drain();
    assertEquals(0, calls.get());
  }

  /**
   * Scenario: Alice's successful response is already queued for presentation when the session
   * changes; the old callback cannot populate Bob's empty state.
   *
   * <ul>
   *   <li>Input: Alice's successful sample response already queued for presentation.
   *   <li>Action: Cancel the session after retrieval but before executing UI callbacks.
   *   <li>Output: Assertions verify empty query, cards, genres, and error state for the new
   *       session.
   * </ul>
   */
  @Test
  void cancelledSessionRejectsSuccessAlreadyQueuedOnUiExecutor() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final SearchMovieController controller =
        new SearchMovieController(MovieApiFactory.sampleData()::search, model, worker, ui);
    controller.execute("Inception");
    worker.drain();
    controller.cancelPendingSearch();
    ui.drain();
    assertEquals("", model.getState().getQuery());
    assertTrue(model.getState().getResults().isEmpty());
    assertTrue(model.getState().getAvailableGenres().isEmpty());
    assertNull(model.getState().getErrorMessage());
  }

  /**
   * Scenario: Alice's error and genre callbacks are already queued when she logs out; neither
   * appears in the next session.
   *
   * <ul>
   *   <li>Input: A failing search boundary whose error and genre notifications are already queued.
   *   <li>Action: Cancel Alice's session before draining the UI queue.
   *   <li>Output: Assertions verify that neither the old error nor old genre choices become
   *       visible.
   * </ul>
   */
  @Test
  void cancelledSessionRejectsQueuedErrorsAndGenreChoices() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final SearchMovieController controller =
        new SearchMovieController(output -> failingSearch(output), model, worker, ui);
    controller.execute("missing");
    worker.drain();
    controller.cancelPendingSearch();
    ui.drain();
    assertNull(model.getState().getErrorMessage());
    assertTrue(model.getState().getAvailableGenres().isEmpty());
  }

  /**
   * Scenario: Bob submits a new query after Alice's request is cancelled; only Bob's response
   * reaches the view model.
   *
   * <ul>
   *   <li>Input: Alice's queued query followed by Bob's request after cancellation.
   *   <li>Action: Drain the worker and UI executors after both operations have been submitted.
   *   <li>Output: Assertions verify that Bob's query publishes normally and Alice's work is
   *       discarded.
   * </ul>
   */
  @Test
  void nextSessionSearchPublishesNormallyAfterCancellation() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final SearchMovieViewModel model = new SearchMovieViewModel();
    final SearchMovieController controller =
        new SearchMovieController(MovieApiFactory.sampleData()::search, model, worker, ui);
    controller.execute("Inception");
    controller.cancelPendingSearch();
    controller.execute("Scream");
    worker.drain();
    ui.drain();
    assertEquals("Scream", model.getState().getQuery());
    assertEquals(3, model.getState().getResults().size());
    assertNull(model.getState().getErrorMessage());
  }

  private static SearchMovieInputBoundary failingSearch(SearchMovieOutputBoundary output) {
    return new SearchMovieInputBoundary() {
      @Override
      public void execute(SearchMovieInputData input) {
        output.prepareFailView("Alice's failed search");
      }

      @Override
      public void loadFilterOptions() {
        output.prepareFilterOptionsView(List.of("Alice's observed genre"));
      }
    };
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
