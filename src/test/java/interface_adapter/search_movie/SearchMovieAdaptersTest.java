package interface_adapter.search_movie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import use_case.search_movie.MovieResult;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInputData;
import use_case.search_movie.SearchMovieOutputData;

@Tag("unit")
class SearchMovieAdaptersTest {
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
