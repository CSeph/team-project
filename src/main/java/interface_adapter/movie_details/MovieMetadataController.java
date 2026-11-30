package interface_adapter.movie_details;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import use_case.movie_details.MovieDetailsInputBoundary;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;

/**
 * Async input-port decorator: retrieval runs off the UI thread and only the latest selection wins.
 */
public final class MovieMetadataController implements MovieDetailsInputBoundary {
  private final Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> useCases;
  private final MovieMetadataViewModel viewModel;
  private final Executor worker;
  private final Executor ui;
  private final AtomicLong revision = new AtomicLong();

  /**
   * Accepts factories and executors through injection; this adapter has no Swing or HTTP
   * dependency.
   *
   * @param useCases creates an application input port for a request-specific output boundary
   * @param viewModel observable output state
   * @param worker executor for potentially blocking retrieval
   * @param ui executor for state changes and notifications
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

  @Override
  public void execute(String id) {
    final long request = revision.incrementAndGet();
    publish(request, viewModel::beginLoading);
    final MovieMetadataPresenter presenter = new MovieMetadataPresenter(viewModel);
    final MovieDetailsOutputBoundary output =
        new MovieDetailsOutputBoundary() {
          @Override
          public void prepareSuccessView(MovieDetailsOutputData data) {
            publish(request, () -> presenter.prepareSuccessView(data));
          }

          @Override
          public void prepareFailView(String message) {
            publish(request, () -> presenter.prepareFailView(message));
          }
        };
    worker.execute(() -> useCases.apply(output).execute(id));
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
