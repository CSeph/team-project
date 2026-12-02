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

/**
 * Serializes saved-movie operations outside the UI thread and rejects stale presentation outcomes.
 *
 * <ul>
 *   <li>Input: Swing actions submit lookup, save, or removal through the input boundary.
 *   <li>Action: serializes worker operations and checks the selection and account session.
 *   <li>Output: the UI executor delivers the latest valid outcome to the saved-movie presenter.
 * </ul>
 *
 * <p>SOLID: DIP uses application input/output interfaces and injected executors. Pattern: Decorator
 * adds asynchronous ordering and presentation guards to the existing saved-movie input operations.
 */
public class SavedMoviesController implements SavedMoviesInputBoundary {
  private final Function<SavedMoviesOutputBoundary, SavedMoviesInputBoundary> useCases;
  private final SavedMoviesViewModel viewModel;
  private final ProfileOverviewViewModel profileViewModel;
  private final Supplier<String> currentUsername;
  private final Executor worker;
  private final Executor ui;
  private final AtomicLong revision = new AtomicLong();
  private CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);

  /**
   * Injects the saved-movie operation factory and its UI/worker destinations.
   *
   * <ul>
   *   <li>Input: the composition root supplies application ports, models, session and executors.
   *   <li>Action: retains the collaborators without running an operation or creating Swing widgets.
   *   <li>Output: UI actions can invoke this decorator through the existing input interface.
   * </ul>
   *
   * <p>SOLID: DIP keeps this adapter independent of concrete storage and Swing. Pattern: Decorator.
   *
   * @param useCases factory binding a request-specific output boundary to the application input
   * @param viewModel selected-movie state supplied by composition
   * @param profileViewModel existing profile state, or null for an independently embedded panel
   * @param currentUsername existing account-session supplier
   * @param worker executor for potentially blocking persistence operations
   * @param ui executor for presentation updates and listener notifications
   */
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

  /**
   * Looks up the selected movie's saved membership asynchronously.
   *
   * <ul>
   *   <li>Input: a movie selection listener calls this operation on the UI executor.
   *   <li>Action: immediately clears stale membership and queues the application lookup.
   *   <li>Output: the presenter publishes membership for the latest valid selection.
   * </ul>
   *
   * <p>SOLID: OCP adds scheduling without changing the use case. Pattern: Decorator.
   *
   * @param movieId provider identity selected by the metadata panel
   */
  public void load(String movieId) {
    load(currentUsername.get(), movieId);
  }

  /**
   * Schedules membership retrieval for the account captured when a selection was made.
   *
   * <ul>
   *   <li>Input: a caller supplies the immutable request owner and selected provider ID.
   *   <li>Action: keeps that owner attached to queued application work and presentation guards.
   *   <li>Output: only the matching account and latest selection receive membership state.
   * </ul>
   *
   * <p>SOLID: DIP forwards account context through the input port. Pattern: Decorator.
   *
   * @param username account captured when the selection was submitted
   * @param movieId provider identity selected by the metadata panel
   */
  @Override
  public void load(String username, String movieId) {
    submit(username, movieId, true, input -> input.load(username, movieId));
  }

  /**
   * Saves the displayed immutable movie without retrieving its API information again.
   *
   * <ul>
   *   <li>Input: a metadata-panel action supplies its already loaded movie on the UI executor.
   *   <li>Action: immediately marks progress and queues the application save operation.
   *   <li>Output: a valid committed outcome updates selected membership and matching profile cards.
   * </ul>
   *
   * <p>SOLID: SRP leaves collection rules to the use case. Pattern: Decorator.
   *
   * @param movie immutable metadata currently displayed by the selected-movie panel
   */
  public void save(Movie movie) {
    save(currentUsername.get(), movie);
  }

  /**
   * Schedules a save without resolving a different owner when its worker eventually runs.
   *
   * <ul>
   *   <li>Input: a caller supplies the account captured at Save and its already-loaded movie.
   *   <li>Action: forwards that account unchanged through validation, persistence and output.
   *   <li>Output: the submitted account alone can receive the saved movie.
   * </ul>
   *
   * <p>SOLID: SRP adds scheduling without choosing persistence ownership. Pattern: Decorator.
   *
   * @param username account captured when Save was clicked
   * @param movie selected immutable metadata
   */
  @Override
  public void save(String username, Movie movie) {
    submit(
        username,
        movie == null ? null : movie.getId(),
        false,
        input -> input.save(username, movie));
  }

  /**
   * Removes one movie from the active account's collection asynchronously.
   *
   * <ul>
   *   <li>Input: a metadata action or profile-card callback supplies the ID on the UI executor.
   *   <li>Action: immediately marks progress and queues the application removal operation.
   *   <li>Output: the presenter updates the selected status and matching profile collection.
   * </ul>
   *
   * <p>SOLID: OCP wraps the existing removal contract with scheduling. Pattern: Decorator.
   *
   * @param movieId provider identity supplied by the selected movie or a saved profile card
   */
  public void remove(String movieId) {
    remove(currentUsername.get(), movieId);
  }

  /**
   * Schedules removal for the account captured when the button was clicked.
   *
   * <ul>
   *   <li>Input: a caller supplies the captured account and a saved provider identity.
   *   <li>Action: forwards the original owner instead of using a later login session.
   *   <li>Output: only that account's collection can be edited and presented.
   * </ul>
   *
   * <p>SOLID: DIP preserves explicit ownership across the application boundary. Pattern: Decorator.
   *
   * @param username account captured when Remove was clicked
   * @param movieId selected provider identity
   */
  @Override
  public void remove(String username, String movieId) {
    submit(username, movieId, false, input -> input.remove(username, movieId));
  }

  /**
   * Queues an operation behind previous persistence work while capturing its presentation context.
   *
   * <ul>
   *   <li>Input: a public input operation supplies its captured owner, ID, flag and invocation.
   *   <li>Action: marks progress and serializes work without resolving ownership a second time.
   *   <li>Output: a request-specific output boundary forwards valid results to the UI executor.
   * </ul>
   *
   * <p>SOLID: SRP centralizes scheduling without implementing collection rules. Pattern: Decorator.
   *
   * @param username account already captured when the UI action was submitted
   * @param movieId provider identity associated with this operation
   * @param lookup whether membership must be cleared before a lookup
   * @param action invocation of the application input boundary supplied by the public operation
   */
  private synchronized void submit(
      String username, String movieId, boolean lookup, Consumer<SavedMoviesInputBoundary> action) {
    final long request = revision.incrementAndGet();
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
          /**
           * Forwards successful output only for the account captured when the action was submitted.
           *
           * <ul>
           *   <li>Input: the use case supplies a collection snapshot to this request's output port.
           *   <li>Action: checks the snapshot account before scheduling presentation.
           *   <li>Output: the latest matching request reaches the saved-movie presenter on the UI.
           * </ul>
           *
           * <p>SOLID: DIP receives application output through its interface. Pattern: Decorator.
           *
           * @param data confirmed saved-movie result from the use case
           */
          @Override
          public void prepareSuccessView(SavedMoviesOutputData data) {
            if (!Objects.equals(username, data.getUsername())) {
              publishSessionFailure(request);
              return;
            }
            publish(request, username, () -> presenter.prepareSuccessView(data));
          }

          /**
           * Forwards an application failure through the request's presentation guards.
           *
           * <ul>
           *   <li>Input: the use case supplies an actionable failure explanation.
           *   <li>Action: schedules the explanation with selection and session validation.
           *   <li>Output: the latest valid failure reaches the saved-movie presenter on the UI.
           * </ul>
           *
           * <p>SOLID: DIP retains the application output contract. Pattern: Decorator.
           *
           * @param message failure explanation supplied by the use case
           */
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

  /**
   * Applies an outcome on the UI executor only while its selection and session remain current.
   *
   * <ul>
   *   <li>Input: a request-specific output callback supplies its revision, username, and update.
   *   <li>Action: discards superseded output and clears membership after an account-session change.
   *   <li>Output: the matching presenter updates the observing views or a session error is shown.
   * </ul>
   *
   * <p>SOLID: SRP keeps stale-output policy in this scheduling adapter. Pattern: Decorator.
   *
   * @param request revision captured when the operation was submitted
   * @param username account captured when the operation was submitted
   * @param update presentation action supplied by the request-specific output callback
   */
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

  /**
   * Publishes a session mismatch without exposing another account's saved state.
   *
   * <ul>
   *   <li>Input: the worker or output callback reports the submitted revision's account mismatch.
   *   <li>Action: clears confirmed membership for the latest request and ends its pending state.
   *   <li>Output: the selected-movie observer receives an instruction to reopen its selection.
   * </ul>
   *
   * <p>SOLID: SRP confines session-error presentation to the adapter. Pattern: Decorator.
   *
   * @param request revision associated with the failed session check
   */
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
