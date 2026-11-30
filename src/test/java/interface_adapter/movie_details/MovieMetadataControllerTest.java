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
