package interface_adapter.movie_details;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.movie_details.MovieDetailsOutputData;

@Tag("unit")
class MovieMetadataControllerTest {
  /**
   * Checks behavior with separate queued worker and UI executors.
   *
   * <ul>
   *   <li>Input: separate queued worker and UI executors.
   *   <li>Action: request details and drain each executor in order.
   *   <li>Output: retrieval runs in worker work and presentation changes occur only through UI
   *       work.
   * </ul>
   */
  @Test
  void retrievalAndNotificationsUseTheirInjectedExecutors() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(MovieApiFactory.sampleData()::details, model, worker, ui);
    controller.execute("tt-6");
    assertFalse(model.isLoading());
    assertEquals(1, worker.tasks.size());
    ui.drain();
    assertTrue(model.isLoading());
    worker.drain();
    assertNull(model.getMovie());
    ui.drain();
    assertEquals("Inception", model.getMovie().getTitle());
    assertFalse(model.isLoading());
  }

  /**
   * Checks behavior with two selected movies whose worker tasks finish out of order.
   *
   * <ul>
   *   <li>Input: two selected movies whose worker tasks finish out of order.
   *   <li>Action: complete the newer request before the older successful request.
   *   <li>Output: the newer movie remains displayed.
   * </ul>
   */
  @Test
  void slowEarlierSuccessCannotOverwriteNewerSelection() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(MovieApiFactory.sampleData()::details, model, worker, ui);
    controller.execute("tt-6");
    controller.execute("tt-7");
    worker.tasks.remove(1).run();
    ui.drain();
    assertEquals("Interstellar", model.getMovie().getTitle());
    worker.drain();
    ui.drain();
    assertEquals("Interstellar", model.getMovie().getTitle());
  }

  /**
   * Checks behavior with an earlier missing movie and a newer valid selection.
   *
   * <ul>
   *   <li>Input: an earlier missing movie and a newer valid selection.
   *   <li>Action: complete the newer request before delivering the old failure.
   *   <li>Output: the old error cannot clear the newer successful details.
   * </ul>
   */
  @Test
  void slowEarlierFailureCannotClearNewerSuccess() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(MovieApiFactory.sampleData()::details, model, worker, ui);
    controller.execute("missing");
    controller.execute("tt-6");
    worker.tasks.remove(1).run();
    worker.drain();
    ui.drain();
    assertEquals("Inception", model.getMovie().getTitle());
    assertNull(model.getErrorMessage());
  }

  /**
   * Scenario: a successful old selection waits in the UI queue when the newest movie is missing.
   *
   * <ul>
   *   <li>Input: an earlier successful details callback and a newer not-found selection.
   *   <li>Action: finish both worker requests before presenting their queued outcomes.
   *   <li>Output: the newest not-found failure remains visible and no older movie is restored.
   * </ul>
   */
  @Test
  void queuedEarlierSuccessCannotHideLatestMovieNotFound() {
    final Queue worker = new Queue();
    final Queue ui = new Queue();
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(MovieApiFactory.sampleData()::details, model, worker, ui);

    controller.execute("tt-6");
    worker.drain();
    controller.execute("missing");
    worker.drain();
    ui.drain();

    assertNull(model.getMovie());
    assertEquals("movienotfound", model.getErrorMessage());
    assertFalse(model.isLoading());
  }

  /**
   * Checks behavior with a previously loaded movie followed by null or unknown IDs.
   *
   * <ul>
   *   <li>Input: a previously loaded movie followed by null or unknown IDs.
   *   <li>Action: execute each invalid selection after a success.
   *   <li>Output: stale details clear and an appropriate failure replaces the loading state.
   * </ul>
   */
  @Test
  void nullAndMissingSelectionsClearOldDetails() {
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final MovieMetadataController controller =
        new MovieMetadataController(
            MovieApiFactory.sampleData()::details, model, Runnable::run, Runnable::run);
    controller.execute("tt-6");
    controller.execute(null);
    assertNull(model.getMovie());
    assertNotNull(model.getErrorMessage());
    controller.execute("tt-6");
    assertNull(model.getErrorMessage());
    controller.execute("missing");
    assertEquals("movienotfound", model.getErrorMessage());
    assertFalse(model.isLoading());
  }

  /**
   * Checks behavior with an observed metadata model and the real presenter.
   *
   * <ul>
   *   <li>Input: an observed metadata model and the real presenter.
   *   <li>Action: publish loading, success, then error outcomes.
   *   <li>Output: observers receive each transition and final errors clear prior movie data.
   * </ul>
   */
  @Test
  void presenterAndViewModelNotifyEveryStateTransition() {
    final MovieMetadataViewModel model = new MovieMetadataViewModel();
    final List<String> states = new ArrayList<>();
    model.addListener(
        () ->
            states.add(
                model.isLoading() ? "loading" : model.getMovie() == null ? "error" : "success"));
    final MovieMetadataPresenter presenter = new MovieMetadataPresenter(model);
    model.beginLoading();
    presenter.prepareSuccessView(
        new MovieDetailsOutputData(new Movie("1", "Title", 0, null, List.of(), Double.NaN, null)));
    presenter.prepareFailView("offline");
    assertEquals(List.of("loading", "success", "error"), states);
    assertNull(model.getMovie());
    assertEquals("offline", model.getErrorMessage());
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
