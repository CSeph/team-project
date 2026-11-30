package interface_adapter.search_movie;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInputData;
import use_case.search_movie.SearchMovieOutputBoundary;
import use_case.search_movie.SearchMovieOutputData;
import use_case.search_movie.filter.GenreFilter;
import use_case.search_movie.filter.MinRatingFilter;
import use_case.search_movie.filter.MovieFilter;
import use_case.search_movie.filter.ReleaseYearFilter;

/**
 * Converts search controls into application requests and optionally dispatches them asynchronously.
 */
public class SearchMovieController {

  private final SearchMovieInputBoundary searchMovieInteractor;

  /**
   * Connects UI requests to the application input boundary.
   *
   * @param searchMovieInteractor application input boundary for movie searches
   */
  public SearchMovieController(SearchMovieInputBoundary searchMovieInteractor) {
    this.searchMovieInteractor = searchMovieInteractor;
  }

  /** Connects existing search behavior to worker/UI executors without blocking Swing listeners. */
  public SearchMovieController(
      Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> useCases,
      SearchMovieViewModel viewModel,
      Executor worker,
      Executor ui) {
    this(new AsyncSearch(useCases, viewModel, worker, ui));
  }

  /**
   * Starts this application operation through its input boundary.
   *
   * @param query movie title supplied by the caller
   */
  public void execute(String query) {
    execute(query, null, null, null);
  }

  /**
   * Starts this application operation through its input boundary.
   *
   * @param query movie title supplied by the caller
   * @param genres genre filters to apply, or null to omit this filter
   * @param releaseYear release-year filter, or null to omit this filter
   * @param minRating minimum-rating filter, or null to omit this filter
   */
  public void execute(String query, List<String> genres, Integer releaseYear, Double minRating) {
    final List<MovieFilter> filters = new ArrayList<>();
    if (genres != null) {
      for (String genre : genres) {
        filters.add(new GenreFilter(genre));
      }
    }
    if (releaseYear != null) {
      filters.add(new ReleaseYearFilter(releaseYear));
    }
    if (minRating != null) {
      filters.add(new MinRatingFilter(minRating));
    }
    searchMovieInteractor.execute(new SearchMovieInputData(query, filters));
  }

  /** Loads the available search-filter choices through the application input port. */
  public void loadFilterOptions() {
    searchMovieInteractor.loadFilterOptions();
  }

  /** Decorates the existing input port and suppresses responses from superseded searches. */
  private static final class AsyncSearch implements SearchMovieInputBoundary {
    private final Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> useCases;
    private final SearchMoviePresenter presenter;
    private final Executor worker;
    private final Executor ui;
    private final AtomicLong revision = new AtomicLong();

    private AsyncSearch(
        Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> useCases,
        SearchMovieViewModel viewModel,
        Executor worker,
        Executor ui) {
      this.useCases = Objects.requireNonNull(useCases);
      this.presenter = new SearchMoviePresenter(Objects.requireNonNull(viewModel));
      this.worker = Objects.requireNonNull(worker);
      this.ui = Objects.requireNonNull(ui);
    }

    @Override
    public void execute(SearchMovieInputData input) {
      final long request = revision.incrementAndGet();
      worker.execute(
          () -> {
            final SearchMovieInputBoundary useCase = useCases.apply(output(request));
            useCase.execute(input);
            if (revision.get() == request) {
              useCase.loadFilterOptions();
            }
          });
    }

    @Override
    public void loadFilterOptions() {
      final long request = revision.get();
      worker.execute(() -> useCases.apply(output(request)).loadFilterOptions());
    }

    private SearchMovieOutputBoundary output(long request) {
      return new SearchMovieOutputBoundary() {
        @Override
        public void prepareSuccessView(SearchMovieOutputData data) {
          publish(request, () -> presenter.prepareSuccessView(data));
        }

        @Override
        public void prepareFailView(String message) {
          publish(request, () -> presenter.prepareFailView(message));
        }

        @Override
        public void prepareFilterOptionsView(List<String> genres) {
          publish(request, () -> presenter.prepareFilterOptionsView(genres));
        }
      };
    }

    private void publish(long request, Runnable update) {
      ui.execute(
          () -> {
            if (revision.get() == request) {
              update.run();
            }
          });
    }
  }
}
