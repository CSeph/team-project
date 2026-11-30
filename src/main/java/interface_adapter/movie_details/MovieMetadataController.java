package interface_adapter.movie_details;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import use_case.movie_details.MovieDetailsInputBoundary;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;

/**
 * Decorates the details input port with asynchronous retrieval and selection versioning.
 *
 * <ul>
 *   <li>Input: A selecting view supplies a movie identity and composition injects use
 *       cases/executors.
 *   <li>Action: Decorates the details input port with asynchronous retrieval and selection
 *       versioning.
 *   <li>Output: The latest outcome reaches the metadata presenter on the supplied UI executor.
 * </ul>
 *
 * <p>SOLID: OCP adds scheduling and stale-result protection without changing details rules.
 *
 * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
 * interactor.
 */
public final class MovieMetadataController implements MovieDetailsInputBoundary {
  private final Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> useCases;
  private final MovieMetadataViewModel viewModel;
  private final Executor worker;
  private final Executor ui;
  private final AtomicLong revision = new AtomicLong();

  /**
   * Stores those injectable boundaries without importing Swing or HTTP.
   *
   * <ul>
   *   <li>Input: Composition supplies a details factory, observable model, worker, and UI executor.
   *   <li>Action: Stores those injectable boundaries without importing Swing or HTTP.
   *   <li>Output: Selecting views receive an asynchronous MovieDetailsInputBoundary decorator.
   * </ul>
   *
   * <p>SOLID: OCP adds scheduling and stale-result protection without changing details rules.
   *
   * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
   * interactor.
   *
   * @param useCases factory that connects each output adapter to a fresh input-boundary
   *     implementation
   * @param viewModel observable presentation state supplied by composition
   * @param worker executor for potentially blocking provider work
   * @param ui executor for presentation updates, normally Swing event dispatch
   */
  public MovieMetadataController(
      Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> useCases,
      MovieMetadataViewModel viewModel,
      Executor worker,
      Executor ui) {
    this.useCases = Objects.requireNonNull(useCases);
    this.viewModel = Objects.requireNonNull(viewModel);
    this.worker = Objects.requireNonNull(worker);
    this.ui = Objects.requireNonNull(ui);
  }

  /**
   * Marks loading, schedules retrieval, and ties every callback to this selection revision.
   *
   * <ul>
   *   <li>Input: The movie-results or profile selection callback supplies a provider identity.
   *   <li>Action: Marks loading, schedules retrieval, and ties every callback to this selection
   *       revision.
   *   <li>Output: The current selection reaches the metadata presenter on the UI executor.
   * </ul>
   *
   * <p>SOLID: OCP adds scheduling and stale-result protection without changing details rules.
   *
   * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
   * interactor.
   *
   * @param id provider identity supplied by the selecting caller
   */
  @Override
  public void execute(String id) {
    final long request = revision.incrementAndGet();
    publish(request, viewModel::beginLoading);
    final MovieMetadataPresenter presenter = new MovieMetadataPresenter(viewModel);
    final MovieDetailsOutputBoundary output =
        new MovieDetailsOutputBoundary() {
          /**
           * Queues the corresponding presenter success callback through the revision guard.
           *
           * <ul>
           *   <li>Input: The delegated interactor supplies a successful response for this request
           *       revision.
           *   <li>Action: Queues the corresponding presenter success callback through the revision
           *       guard.
           *   <li>Output: Only a current selection/search updates its observable view model on the
           *       UI executor.
           * </ul>
           *
           * <p>SOLID: OCP adds scheduling and stale-result protection without changing details
           * rules.
           *
           * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
           * interactor.
           *
           * @param data successful response DTO supplied by the interactor
           */
          @Override
          public void prepareSuccessView(MovieDetailsOutputData data) {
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
           * <p>SOLID: OCP adds scheduling and stale-result protection without changing details
           * rules.
           *
           * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
           * interactor.
           *
           * @param message readable application failure message
           */
          @Override
          public void prepareFailView(String message) {
            publish(request, () -> presenter.prepareFailView(message));
          }
        };
    worker.execute(() -> useCases.apply(output).execute(id));
  }

  /**
   * Queues the update on the UI executor and rejects superseded selections.
   *
   * <ul>
   *   <li>Input: A loading or retrieval callback supplies its revision and presentation update.
   *   <li>Action: Queues the update on the UI executor and rejects superseded selections.
   *   <li>Output: Only current loading/results/errors reach the metadata view model.
   * </ul>
   *
   * <p>SOLID: OCP adds scheduling and stale-result protection without changing details rules.
   *
   * <p>Pattern: Decorator implementing the same MovieDetailsInputBoundary as the delegated
   * interactor.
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
