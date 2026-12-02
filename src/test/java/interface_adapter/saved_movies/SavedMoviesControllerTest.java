package interface_adapter.saved_movies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.saved_movies.SavedMoviesInputBoundary;
import use_case.saved_movies.SavedMoviesInteractor;
import use_case.saved_movies.SavedMoviesOutputData;

/** Exercises asynchronous saved-movie ordering, presentation, failures, and session changes. */
class SavedMoviesControllerTest {
  private final MemoryStore store = new MemoryStore();
  private final SavedMoviesViewModel model = new SavedMoviesViewModel();
  private final ProfileOverviewViewModel profile = new ProfileOverviewViewModel();
  private final QueueExecutor worker = new QueueExecutor();
  private final Movie movie = new Movie("13605", "Minions", 2015, null, List.of(), Double.NaN, "");

  /**
   * Scenario: a matching account profile and queued worker executor.
   *
   * <ul>
   *   <li>Given: a matching account profile and queued worker executor.
   *   <li>When: membership, save, and removal are released one operation at a time.
   *   <li>Then: storage runs off the caller and both view models reflect committed outcomes.
   * </ul>
   */
  @Test
  void loadIsOffloadedAndSavePublishesBothExistingViewsWithoutNavigation() {
    profile.getState().setUsername("Toby");
    final SavedMoviesController controller = controller(Runnable::run);
    controller.load(movie.getId());
    assertTrue(model.isBusy());
    assertFalse(model.isLoaded());
    assertEquals(0, store.reads);
    worker.runNext();
    assertTrue(model.isLoaded());
    assertFalse(model.isSaved());
    controller.save(movie);
    assertTrue(model.isBusy());
    assertTrue(store.movies.isEmpty());
    worker.runNext();
    assertFalse(model.isBusy());
    assertTrue(model.isSaved());
    assertEquals(movie.getId(), profile.getState().getSavedMovies().get(0).getId());
    controller.remove(movie.getId());
    worker.runNext();
    assertFalse(model.isSaved());
    assertTrue(profile.getState().getSavedMovies().isEmpty());
    assertNull(profile.getState().getErrorMessage());
  }

  /**
   * Scenario: save and remove requests followed by another selected movie.
   *
   * <ul>
   *   <li>Given: save and remove requests followed by another selected movie.
   *   <li>When: the serialized worker queue is drained.
   *   <li>Then: mutations keep submission order and only the newest selection is presented.
   * </ul>
   */
  @Test
  void queuedMutationsExecuteInOrderAndOnlyLatestSelectionIsPresented() {
    final SavedMoviesController controller = controller(Runnable::run);
    controller.save(movie);
    controller.remove(movie.getId());
    controller.load("another-movie");
    assertEquals(1, worker.tasks.size());
    worker.runNext();
    assertEquals("another-movie", model.getMovieId());
    assertTrue(model.isBusy());
    worker.runNext();
    worker.runNext();
    assertEquals(List.of("save:13605", "remove:13605"), store.mutations);
    assertTrue(store.getSavedMovies("Toby").isEmpty());
    assertEquals("another-movie", model.getMovieId());
    assertFalse(model.isSaved());
    assertFalse(model.isBusy());
  }

  /**
   * Scenario: a save queued for the currently signed-in account.
   *
   * <ul>
   *   <li>Given: a save queued for the currently signed-in account.
   *   <li>When: another account becomes active before the worker runs.
   *   <li>Then: no mutation occurs and stale saved membership is cleared.
   * </ul>
   */
  @Test
  void accountChangedBeforeWorkerRunsRejectsQueuedMutation() {
    final SavedMoviesController controller = controller(Runnable::run);
    controller.save(movie);
    store.username = "Sarina";
    worker.runNext();
    assertTrue(store.mutations.isEmpty());
    assertFalse(model.isLoaded());
    assertFalse(model.isBusy());
    assertTrue(model.getErrorMessage().contains("session changed"));
  }

  /**
   * Scenario: a completed save whose presentation callback is still queued.
   *
   * <ul>
   *   <li>Given: a completed save whose presentation callback is still queued.
   *   <li>When: the active account changes before that callback runs.
   *   <li>Then: the prior account retains its write but the new account receives no stale state.
   * </ul>
   */
  @Test
  void accountChangedBeforePresentationDoesNotPublishAnotherUsersMembership() {
    final QueueExecutor ui = new QueueExecutor();
    final SavedMoviesController controller = controller(ui);
    controller.save(movie);
    worker.runNext();
    assertEquals(1, store.getSavedMovies("Toby").size());
    store.username = "Sarina";
    ui.runNext();
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
    assertNotNull(model.getErrorMessage());
    assertTrue(profile.getState().getSavedMovies().isEmpty());
  }

  /**
   * Scenario: a saved movie and then a different signed-in account.
   *
   * <ul>
   *   <li>Given: a saved movie and then a different signed-in account.
   *   <li>When: the new account opens the same provider identity.
   *   <li>Then: the prior account membership is cleared before the new lookup completes.
   * </ul>
   */
  @Test
  void lookupClearsMembershipEvenWhenAnotherAccountOpensTheSameMovie() {
    final SavedMoviesController controller = controller(Runnable::run);
    controller.save(movie);
    worker.runNext();
    store.username = "Sarina";
    controller.load(movie.getId());
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
    worker.runNext();
    assertFalse(model.isSaved());
    assertTrue(model.isLoaded());
  }

  /**
   * Scenario: confirmed saved membership followed by a failing removal write.
   *
   * <ul>
   *   <li>Given: confirmed saved membership followed by a failing removal write.
   *   <li>When: the error is presented and the operation is retried after recovery.
   *   <li>Then: the confirmed state survives failure and a successful retry updates both views.
   * </ul>
   */
  @Test
  void storageFailureKeepsConfirmedMembershipAndAllowsAnotherAttempt() {
    profile.getState().setUsername("Toby");
    final SavedMoviesController controller = controller(Runnable::run);
    controller.save(movie);
    worker.runNext();
    store.fail = true;
    controller.remove(movie.getId());
    worker.runNext();
    assertTrue(model.isSaved());
    assertTrue(model.isLoaded());
    assertFalse(model.isBusy());
    assertNotNull(model.getErrorMessage());
    assertNotNull(profile.getState().getErrorMessage());
    assertEquals(1, profile.getState().getSavedMovies().size());
    store.fail = false;
    controller.remove(movie.getId());
    worker.runNext();
    assertNull(model.getErrorMessage());
    assertTrue(profile.getState().getSavedMovies().isEmpty());
  }

  /**
   * Scenario: a presenter for one account and a profile model for another.
   *
   * <ul>
   *   <li>Given: a presenter for one account and a profile model for another.
   *   <li>When: success and failure are presented.
   *   <li>Then: selected-movie observers are notified without modifying the other profile.
   * </ul>
   */
  @Test
  void presenterPreservesOtherProfilesAndNotifiesObservers() {
    profile.getState().setUsername("Sarina");
    final int[] changes = {0};
    model.addListener(() -> changes[0]++);
    final SavedMoviesPresenter presenter = new SavedMoviesPresenter(model, profile, "Toby");
    presenter.prepareSuccessView(
        new SavedMoviesOutputData("Toby", movie.getId(), true, List.of(movie)));
    presenter.prepareFailView("Unable to save.");
    assertEquals(2, changes[0]);
    assertTrue(profile.getState().getSavedMovies().isEmpty());
    assertNull(profile.getState().getErrorMessage());
    assertEquals("Unable to save.", model.getErrorMessage());
  }

  /**
   * Scenario: two selections with delayed UI callbacks.
   *
   * <ul>
   *   <li>Given: two selections with delayed UI callbacks.
   *   <li>When: the older callback runs after the newer request has begun.
   *   <li>Then: the old outcome cannot replace the new selection or end its progress state.
   * </ul>
   */
  @Test
  void delayedUiCallbacksCannotReplaceTheNewerSelectedMovie() {
    final QueueExecutor ui = new QueueExecutor();
    final SavedMoviesController controller = controller(ui);
    controller.load(movie.getId());
    worker.runNext();
    controller.load("different-selection");
    worker.runNext();
    ui.runNext();
    assertEquals("different-selection", model.getMovieId());
    assertTrue(model.isBusy());
    assertFalse(model.isLoaded());
    ui.runNext();
    assertEquals("different-selection", model.getMovieId());
    assertFalse(model.isBusy());
    assertTrue(model.isLoaded());
  }

  /**
   * Scenario: a use case returning output for an account other than the captured owner.
   *
   * <ul>
   *   <li>Given: a use case returning output for an account other than the captured owner.
   *   <li>When: the controller receives that mismatched snapshot.
   *   <li>Then: neither saved membership nor profile movies receive another account data.
   * </ul>
   */
  @Test
  void outputForAnotherAccountCannotReachEitherPresentationDestination() {
    profile.getState().setUsername("Toby");
    final SavedMoviesController controller =
        new SavedMoviesController(
            output ->
                new SavedMoviesInputBoundary() {
                  @Override
                  public void load(String username, String id) {
                    output.prepareSuccessView(
                        new SavedMoviesOutputData("Other", id, true, List.of(movie)));
                  }

                  @Override
                  public void save(String username, Movie value) {
                    load(username, value.getId());
                  }

                  @Override
                  public void remove(String username, String id) {
                    load(username, id);
                  }
                },
            model,
            profile,
            () -> "Toby",
            Runnable::run,
            Runnable::run);
    controller.load(movie.getId());
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
    assertFalse(model.isBusy());
    assertTrue(model.getErrorMessage().contains("session changed"));
    assertTrue(profile.getState().getSavedMovies().isEmpty());
    assertNull(profile.getState().getErrorMessage());
  }

  /**
   * Scenario: logged-out profile state and an independently embedded saved view.
   *
   * <ul>
   *   <li>Given: logged-out profile state and an independently embedded saved view.
   *   <li>When: guest errors and a standalone success are presented.
   *   <li>Then: guest errors do not alter the cleared profile and standalone presentation succeeds.
   * </ul>
   */
  @Test
  void guestFailureDoesNotModifyTheResetProfileAndStandaloneSuccessNeedsNoProfile() {
    for (String guest : new String[] {null, "", "  "}) {
      new SavedMoviesPresenter(model, profile, guest).prepareFailView("Please log in.");
      assertNull(profile.getState().getErrorMessage());
    }
    final SavedMoviesPresenter presenter = new SavedMoviesPresenter(model, null, "Toby");
    presenter.prepareSuccessView(
        new SavedMoviesOutputData("Toby", movie.getId(), true, List.of(movie)));
    assertTrue(model.isLoaded());
    assertTrue(model.isSaved());
    assertNull(model.getErrorMessage());
  }

  /**
   * Scenario: a signed-in account with no selected movie.
   *
   * <ul>
   *   <li>Given: a signed-in account with no selected movie.
   *   <li>When: null lookup, save, and removal requests run.
   *   <li>Then: validation finishes progress without storage reads or mutations.
   * </ul>
   */
  @Test
  void nullSelectionsBecomeValidationFailuresWithoutStartingStorageMutations() {
    final SavedMoviesController controller = controller(Runnable::run);
    controller.load(null);
    worker.runNext();
    assertFalse(model.isBusy());
    assertFalse(model.isLoaded());
    assertNotNull(model.getErrorMessage());
    controller.save(null);
    worker.runNext();
    assertFalse(model.isBusy());
    assertNotNull(model.getErrorMessage());
    controller.remove(null);
    worker.runNext();
    assertFalse(model.isBusy());
    assertNotNull(model.getErrorMessage());
    assertEquals(0, store.reads);
    assertTrue(store.mutations.isEmpty());
  }

  /**
   * Scenario: a broken use-case factory or an executor that rejects work.
   *
   * <ul>
   *   <li>Given: a broken use-case factory or an executor that rejects work.
   *   <li>When: a membership request is submitted.
   *   <li>Then: progress ends with a safe error rather than leaking internal diagnostics.
   * </ul>
   */
  @Test
  void failedControllerFactoryAndRejectedWorkerBecomeActionableErrors() {
    final SavedMoviesController broken =
        new SavedMoviesController(
            output -> {
              throw new IllegalStateException("internal details");
            },
            model,
            null,
            () -> store.username,
            Runnable::run,
            Runnable::run);
    broken.load(movie.getId());
    assertFalse(model.isBusy());
    assertFalse(model.getErrorMessage().contains("internal details"));
    final Executor rejected =
        task -> {
          throw new RejectedExecutionException();
        };
    final SavedMoviesController unavailable =
        new SavedMoviesController(
            output -> new SavedMoviesInteractor(store, output),
            model,
            null,
            () -> store.username,
            rejected,
            Runnable::run);
    unavailable.load(movie.getId());
    assertFalse(model.isBusy());
    assertNotNull(model.getErrorMessage());
  }

  private SavedMoviesController controller(Executor ui) {
    return new SavedMoviesController(
        output -> new SavedMoviesInteractor(store, output),
        model,
        profile,
        () -> store.username,
        worker,
        ui);
  }

  private static final class QueueExecutor implements Executor {
    private final Queue<Runnable> tasks = new ArrayDeque<>();

    @Override
    public void execute(Runnable task) {
      tasks.add(task);
    }

    private void runNext() {
      final Runnable task = tasks.remove();
      task.run();
    }
  }

  private static final class MemoryStore implements SavedMoviesDataAccessInterface {
    private final Map<String, Map<String, Movie>> movies = new LinkedHashMap<>();
    private final List<String> mutations = new ArrayList<>();
    private String username = "Toby";
    private int reads;
    private boolean fail;

    @Override
    public String getCurrentUsername() {
      return username;
    }

    @Override
    public List<Movie> getSavedMovies(String name) {
      reads++;
      return List.copyOf(movies.getOrDefault(name, Map.of()).values());
    }

    @Override
    public void saveMovie(String name, Movie value) {
      checkStorage();
      mutations.add("save:" + value.getId());
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).put(value.getId(), value);
    }

    @Override
    public void removeMovie(String name, String id) {
      checkStorage();
      mutations.add("remove:" + id);
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).remove(id);
    }

    private void checkStorage() {
      if (fail) {
        throw new IllegalStateException("Cannot replace CSV.");
      }
    }
  }
}
