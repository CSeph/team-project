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

  @Test
  void outputForAnotherAccountCannotReachEitherPresentationDestination() {
    profile.getState().setUsername("Toby");
    final SavedMoviesController controller =
        new SavedMoviesController(
            output ->
                new SavedMoviesInputBoundary() {
                  @Override
                  public void load(String id) {
                    output.prepareSuccessView(
                        new SavedMoviesOutputData("Other", id, true, List.of(movie)));
                  }

                  @Override
                  public void save(Movie value) {
                    load(value.getId());
                  }

                  @Override
                  public void remove(String id) {
                    load(id);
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
