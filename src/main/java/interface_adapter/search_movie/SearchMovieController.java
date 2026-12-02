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
 * Builds the request DTO and delegates through the existing search input boundary.
 *
 * <ul>
 *   <li>Input: The Swing search controls supply a title and optional filter selections.
 *   <li>Action: Builds the request DTO and delegates through the existing search input boundary.
 *   <li>Output: The search interactor receives the request, optionally through an asynchronous
 *       decorator.
 * </ul>
 *
 * <p>SOLID: DIP keeps control handling dependent on the application input interface.
 *
 * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
 */
public class SearchMovieController {

  private final SearchMovieInputBoundary searchMovieInteractor;

  /**
   * Keeps the existing synchronous constructor and optionally wraps the port with AsyncSearch.
   *
   * <ul>
   *   <li>Input: Composition supplies an input boundary, or a use-case factory with presentation
   *       executors.
   *   <li>Action: Keeps the existing synchronous constructor and optionally wraps the port with
   *       AsyncSearch.
   *   <li>Output: The search view receives a controller whose public execute/filter methods remain
   *       compatible.
   * </ul>
   *
   * <p>SOLID: DIP keeps control handling dependent on the application input interface.
   *
   * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
   *
   * @param searchMovieInteractor existing search input boundary supplied by composition
   */
  public SearchMovieController(SearchMovieInputBoundary searchMovieInteractor) {
    this.searchMovieInteractor = searchMovieInteractor;
  }

  /**
   * Keeps the existing synchronous constructor and optionally wraps the port with AsyncSearch.
   *
   * <ul>
   *   <li>Input: Composition supplies an input boundary, or a use-case factory with presentation
   *       executors.
   *   <li>Action: Keeps the existing synchronous constructor and optionally wraps the port with
   *       AsyncSearch.
   *   <li>Output: The search view receives a controller whose public execute/filter methods remain
   *       compatible.
   * </ul>
   *
   * <p>SOLID: DIP keeps control handling dependent on the application input interface.
   *
   * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
   *
   * @param useCases factory that connects each output adapter to a fresh input-boundary
   *     implementation
   * @param viewModel observable presentation state supplied by composition
   * @param worker executor for potentially blocking provider work
   * @param ui executor for presentation updates, normally Swing event dispatch
   */
  public SearchMovieController(
      Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> useCases,
      SearchMovieViewModel viewModel,
      Executor worker,
      Executor ui) {
    this(new AsyncSearch(useCases, viewModel, worker, ui));
  }

  /**
   * Converts selected controls into Strategy filters and constructs the search request DTO.
   *
   * <ul>
   *   <li>Input: Swing search controls supply a title and optional genre/year/rating selections.
   *   <li>Action: Converts selected controls into Strategy filters and constructs the search
   *       request DTO.
   *   <li>Output: The configured search input boundary receives the request.
   * </ul>
   *
   * <p>SOLID: DIP keeps control handling dependent on the application input interface.
   *
   * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
   *
   * @param query title entered in the search control or supplied by a backend caller
   */
  public void execute(String query) {
    execute(query, null, null, null);
  }

  /**
   * Converts selected controls into Strategy filters and constructs the search request DTO.
   *
   * <ul>
   *   <li>Input: Swing search controls supply a title and optional genre/year/rating selections.
   *   <li>Action: Converts selected controls into Strategy filters and constructs the search
   *       request DTO.
   *   <li>Output: The configured search input boundary receives the request.
   * </ul>
   *
   * <p>SOLID: DIP keeps control handling dependent on the application input interface.
   *
   * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @param genres genre labels from the provider or selected search controls
   * @param releaseYear release year, with zero representing unknown metadata
   * @param minRating finite selected threshold between zero and ten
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

  /**
   * Delegates the request through the configured input boundary.
   *
   * <ul>
   *   <li>Input: The composed search screen requests its initial or refreshed genre choices.
   *   <li>Action: Delegates the request through the configured input boundary.
   *   <li>Output: The search interactor sends choices to the presenter, optionally through
   *       AsyncSearch.
   * </ul>
   *
   * <p>SOLID: DIP keeps control handling dependent on the application input interface.
   *
   * <p>Pattern: Adapter for UI inputs; AsyncSearch adds the Decorator pattern.
   */
  public void loadFilterOptions() {
    searchMovieInteractor.loadFilterOptions();
  }

  /**
   * Invalidates unfinished search work when the application changes account sessions.
   *
   * <ul>
   *   <li>Input: the search view receives a synchronous session-reset notification.
   *   <li>Action: advances the asynchronous decorator's revision without sending another query.
   *   <li>Output: queued work and already queued responses from the previous session are ignored.
   * </ul>
   *
   * <p>SOLID: SRP leaves control clearing to the view and retrieval to the use case. Pattern:
   * Decorator adds cancellation to the asynchronous input boundary.
   */
  public void cancelPendingSearch() {
    if (searchMovieInteractor instanceof AsyncSearch) {
      ((AsyncSearch) searchMovieInteractor).cancel();
    }
  }

  /**
   * Decorates the input port with worker dispatch and stale-response suppression.
   *
   * <ul>
   *   <li>Input: The search controller supplies requests and composition supplies executors and a
   *       factory.
   *   <li>Action: Decorates the input port with worker dispatch and stale-response suppression.
   *   <li>Output: Only the latest request reaches the search presenter on the supplied UI executor.
   * </ul>
   *
   * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
   *
   * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
   */
  private static final class AsyncSearch implements SearchMovieInputBoundary {
    private final Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> useCases;
    private final SearchMoviePresenter presenter;
    private final Executor worker;
    private final Executor ui;
    private final AtomicLong revision = new AtomicLong();

    /**
     * Builds a presenter and stores the scheduling dependencies.
     *
     * <ul>
     *   <li>Input: The composition root supplies the use-case factory, view model, and two
     *       executors.
     *   <li>Action: Builds a presenter and stores the scheduling dependencies.
     *   <li>Output: The outer controller receives an input-port decorator with no Swing dependency.
     * </ul>
     *
     * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
     *
     * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
     *
     * @param useCases factory that connects each output adapter to a fresh input-boundary
     *     implementation
     * @param viewModel observable presentation state supplied by composition
     * @param worker executor for potentially blocking provider work
     * @param ui executor for presentation updates, normally Swing event dispatch
     */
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

    /**
     * Schedules a fresh use case on the worker and versions its response callbacks.
     *
     * <ul>
     *   <li>Input: The outer controller supplies a request built from the search controls.
     *   <li>Action: Schedules a fresh use case on the worker and versions its response callbacks.
     *   <li>Output: The latest response reaches the UI-executed presenter; stale responses are
     *       ignored.
     * </ul>
     *
     * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
     *
     * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
     *
     * @param input plain-Java value or request supplied by the calling operation
     */
    @Override
    public void execute(SearchMovieInputData input) {
      final long request = revision.incrementAndGet();
      worker.execute(
          () -> {
            if (revision.get() != request) {
              return;
            }
            final SearchMovieInputBoundary useCase = useCases.apply(output(request));
            useCase.execute(input);
            if (revision.get() == request) {
              useCase.loadFilterOptions();
            }
          });
    }

    /**
     * Schedules genre loading with a request-specific output adapter.
     *
     * <ul>
     *   <li>Input: The outer controller requests available genres for its current search revision.
     *   <li>Action: Schedules genre loading with a request-specific output adapter.
     *   <li>Output: Current genre choices reach the presenter through the UI executor.
     * </ul>
     *
     * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
     *
     * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
     */
    @Override
    public void loadFilterOptions() {
      final long request = revision.get();
      worker.execute(
          () -> {
            if (revision.get() == request) {
              useCases.apply(output(request)).loadFilterOptions();
            }
          });
    }

    /**
     * Cancels the previous session's pending retrieval and presentation callbacks.
     *
     * <ul>
     *   <li>Input: the outer controller reports an account-session reset.
     *   <li>Action: advances the same revision checked by workers and UI callbacks.
     *   <li>Output: no cancelled query, failure, or filter response can repopulate search state.
     * </ul>
     *
     * <p>SOLID: OCP adds cancellation without changing search business rules. Pattern: Decorator.
     */
    private void cancel() {
      revision.incrementAndGet();
    }

    /**
     * Builds a request-specific output adapter that forwards outcomes through publish.
     *
     * <ul>
     *   <li>Input: The scheduling operation supplies the revision that owns the callbacks.
     *   <li>Action: Builds a request-specific output adapter that forwards outcomes through
     *       publish.
     *   <li>Output: The new interactor receives callbacks that cannot update a superseded search.
     * </ul>
     *
     * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
     *
     * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
     *
     * @param request revision assigned to the search or selection that owns this callback
     * @return revision-bound output adapter
     */
    private SearchMovieOutputBoundary output(long request) {
      return new SearchMovieOutputBoundary() {
        /**
         * Queues the corresponding presenter success callback through the revision guard.
         *
         * <ul>
         *   <li>Input: The delegated interactor supplies a successful response for this request
         *       revision.
         *   <li>Action: Queues the corresponding presenter success callback through the revision
         *       guard.
         *   <li>Output: Only a current selection/search updates its observable view model on the UI
         *       executor.
         * </ul>
         *
         * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
         *
         * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
         *
         * @param data successful response DTO supplied by the interactor
         */
        @Override
        public void prepareSuccessView(SearchMovieOutputData data) {
          publish(request, () -> presenter.prepareSuccessView(data));
        }

        /**
         * Queues the corresponding presenter failure callback through the revision guard.
         *
         * <ul>
         *   <li>Input: The delegated interactor supplies a failure for this request revision.
         *   <li>Action: Queues the corresponding presenter failure callback through the revision
         *       guard.
         *   <li>Output: Only a current selection/search publishes its error on the UI executor.
         * </ul>
         *
         * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
         *
         * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
         *
         * @param message readable application failure message
         */
        @Override
        public void prepareFailView(String message) {
          publish(request, () -> presenter.prepareFailView(message));
        }

        /**
         * Queues filter-choice presentation through the revision guard.
         *
         * <ul>
         *   <li>Input: The delegated search interactor supplies genre choices for this request
         *       revision.
         *   <li>Action: Queues filter-choice presentation through the revision guard.
         *   <li>Output: Only the current search updates genre choices on the UI executor.
         * </ul>
         *
         * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
         *
         * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
         *
         * @param genres genre labels from the provider or selected search controls
         */
        @Override
        public void prepareFilterOptionsView(List<String> genres) {
          publish(request, () -> presenter.prepareFilterOptionsView(genres));
        }
      };
    }

    /**
     * Schedules the update on the UI executor and rejects superseded revisions.
     *
     * <ul>
     *   <li>Input: An interactor callback supplies its request revision and a presenter update.
     *   <li>Action: Schedules the update on the UI executor and rejects superseded revisions.
     *   <li>Output: Only the latest result updates the observable search state.
     * </ul>
     *
     * <p>SOLID: OCP adds asynchronous behavior without changing the search interactor.
     *
     * <p>Pattern: Decorator implementing the same SearchMovieInputBoundary as its delegate.
     *
     * @param request revision assigned to the search or selection that owns this callback
     * @param update presentation callback to run for the current revision
     */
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
