package interface_adapter.saved_movies;

import entity.movie.Movie;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import use_case.saved_movies.SavedMoviesInputBoundary;
import use_case.saved_movies.SavedMoviesOutputBoundary;
import use_case.saved_movies.SavedMoviesOutputData;

/** Serializes file operations off the UI thread and rejects stale selections and sessions. */
public class SavedMoviesController implements SavedMoviesInputBoundary {
  private final Function<SavedMoviesOutputBoundary, SavedMoviesInputBoundary> useCases;
  private final SavedMoviesViewModel viewModel;
  private final ProfileOverviewViewModel profileViewModel;
  private final Supplier<String> currentUsername;
  private final Executor worker;
  private final Executor ui;
  private final AtomicLong revision = new AtomicLong();
  private CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);

  /** Injects application boundaries, presentation state, session identity, and executors. */
  public SavedMoviesController(
      Function<SavedMoviesOutputBoundary, SavedMoviesInputBoundary> useCases,
      SavedMoviesViewModel viewModel,
      ProfileOverviewViewModel profileViewModel,
      Supplier<String> currentUsername,
      Executor worker,
      Executor ui) {
    this.useCases = Objects.requireNonNull(useCases);
    this.viewModel = Objects.requireNonNull(viewModel);
    this.profileViewModel = profileViewModel;
    this.currentUsername = Objects.requireNonNull(currentUsername);
    this.worker = Objects.requireNonNull(worker);
    this.ui = Objects.requireNonNull(ui);
  }

  @Override
  public void load(String movieId) {
    submit(movieId, true, input -> input.load(movieId));
  }

  @Override
  public void save(Movie movie) {
    submit(movie == null ? null : movie.getId(), false, input -> input.save(movie));
  }

  @Override
  public void remove(String movieId) {
    submit(movieId, false, input -> input.remove(movieId));
  }

  private synchronized void submit(
      String movieId, boolean lookup, Consumer<SavedMoviesInputBoundary> action) {
    final long request = revision.incrementAndGet();
    final String username = currentUsername.get();
    // Entry points are invoked on the UI executor, just like the existing Swing controllers.
    if (lookup) {
      viewModel.beginLoading(movieId);
    } else {
      viewModel.beginUpdate(movieId);
    }
    final SavedMoviesPresenter presenter =
        new SavedMoviesPresenter(viewModel, profileViewModel, username);
    final SavedMoviesOutputBoundary output =
        new SavedMoviesOutputBoundary() {
          @Override
          public void prepareSuccessView(SavedMoviesOutputData data) {
            publish(request, username, () -> presenter.prepareSuccessView(data));
          }

          @Override
          public void prepareFailView(String message) {
            publish(request, username, () -> presenter.prepareFailView(message));
          }
        };
    pending =
        pending
            .handle((result, error) -> null)
            .thenRunAsync(
                () -> {
                  if (!Objects.equals(username, currentUsername.get())) {
                    publishSessionFailure(request);
                    return;
                  }
                  try {
                    action.accept(useCases.apply(output));
                  } catch (RuntimeException error) {
                    output.prepareFailView("Cannot update saved movies. Please try again.");
                  }
                },
                worker)
            .exceptionally(
                error -> {
                  output.prepareFailView("Cannot update saved movies. Please try again.");
                  return null;
                });
  }

  private void publish(long request, String username, Runnable update) {
    ui.execute(
        () -> {
          if (revision.get() == request) {
            if (Objects.equals(username, currentUsername.get())) {
              update.run();
            } else {
              viewModel.beginLoading(viewModel.getMovieId());
              viewModel.showError("Your account session changed. Please reopen the movie.");
            }
          }
        });
  }

  private void publishSessionFailure(long request) {
    ui.execute(
        () -> {
          if (revision.get() == request) {
            viewModel.beginLoading(viewModel.getMovieId());
            viewModel.showError("Your account session changed. Please reopen the movie.");
          }
        });
  }
}
