package interface_adapter.saved_movies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.account.SupabaseSavedMoviesDataAccessObject;
import entity.movie.Movie;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import support.SavedMovieCloudFixture;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.saved_movies.SavedMoviesInputBoundary;
import use_case.saved_movies.SavedMoviesInteractor;
import use_case.saved_movies.SavedMoviesOutputBoundary;
import use_case.search_movie.MovieResult;

/**
 * Reproduces exact Alice-to-Bob interleavings against authenticated loopback cloud storage.
 *
 * <ul>
 *   <li>Given: two existing accounts, a shared movie store, and controlled executors.
 *   <li>When: Bob logs in at a precisely selected point in Alice's request.
 *   <li>Then: Alice's request never reads, writes, removes, or presents Bob's collection.
 * </ul>
 *
 * <p>SOLID: DIP permits deterministic test doubles around the real persistence port. Pattern role:
 * integration fixture exercising the asynchronous Decorator and input boundary together.
 */
@Tag("integration")
class SavedMovieAccountSwitchTest {
  private SavedMovieCloudFixture cloud;
  private SupabaseSavedMoviesDataAccessObject movies;
  private final SavedMoviesViewModel model = new SavedMoviesViewModel();
  private final ProfileOverviewViewModel profile = new ProfileOverviewViewModel();
  private final Movie aliceMovie = movie("13605", "Alice's selected movie");
  private final Movie bobMovie = movie("13606", "Bob's existing movie");

  /**
   * Supplies separate Auth UUIDs and a committed Bob row before selecting Alice's profile.
   *
   * <ul>
   *   <li>Input: a fresh loopback Auth/storage service and two synthetic identities.
   *   <li>Action: save Bob's baseline, then authenticate Alice against the same service.
   *   <li>Output: controlled worker/UI queues can detect cross-account writes and publication.
   * </ul>
   */
  @BeforeEach
  void prepareAliceAndBob() throws Exception {
    cloud = new SavedMovieCloudFixture();
    cloud.signIn(SavedMovieCloudFixture.BOB, "Bob");
    movies = cloud.store();
    movies.saveMovie("Bob", bobMovie);
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Alice");
    profile.getState().setUsername("Alice");
  }

  /** Stops the isolated backend without touching real accounts or local CSV files. */
  @AfterEach
  void closeProject() {
    cloud.close();
  }

  /**
   * Covers an account switch while Alice's save is still waiting in the worker queue.
   *
   * <ul>
   *   <li>Given: Alice clicks Save before its worker has started.
   *   <li>When: Bob logs in and the queued task is released.
   *   <li>Then: neither account's cloud collection changes and Bob's profile stays intact.
   * </ul>
   */
  @Test
  void bobLoginBeforeTheWorkerStartsRejectsAlicesQueuedSave() throws Exception {
    final QueueExecutor worker = new QueueExecutor();
    final List<String> before = cloud.savedIds(SavedMovieCloudFixture.ALICE);
    final SavedMoviesController controller = controller(movies, worker, Runnable::run);
    controller.save(aliceMovie);
    switchToBob();
    worker.runNext();
    assertUnchangedAfterRejectedRequest(before);
  }

  /**
   * Reproduces the gap between the controller's session check and application validation.
   *
   * <ul>
   *   <li>Given: Alice's save passes the controller's worker-time session check.
   *   <li>When: the use-case factory switches to Bob before returning the interactor.
   *   <li>Then: the original Alice owner is rejected, never replaced by Bob's username.
   * </ul>
   */
  @Test
  void bobLoginBetweenWorkerCheckAndValidationRejectsAlicesSave() throws Exception {
    final List<String> before = cloud.savedIds(SavedMovieCloudFixture.ALICE);
    switchingFactory(movies).save(aliceMovie);
    assertUnchangedAfterRejectedRequest(before);
  }

  /**
   * Covers Bob logging in after Alice's operation is authorized but before its write finishes.
   *
   * <ul>
   *   <li>Given: the interactor validates the immutable owner Alice.
   *   <li>When: the persistence hook switches to Bob immediately before the authenticated cloud
   *       write.
   *   <li>Then: the old-owner write is rejected and cannot alter or display Bob's data.
   * </ul>
   */
  @Test
  void bobLoginBeforeTheCloudWriteRejectsAlicesOriginalOperation() {
    final SavedMoviesDataAccessInterface switchingWrite =
        new ForwardingStore(movies) {
          @Override
          public void saveMovie(String username, Movie value) {
            switchToBob();
            super.saveMovie(username, value);
          }
        };
    controller(switchingWrite, Runnable::run, Runnable::run).save(aliceMovie);
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.ALICE).isEmpty());
    assertBobsCollectionAndProfileUnchanged();
    assertFalse(model.isLoaded());
    assertTrue(model.getErrorMessage().contains("session changed"));
  }

  /**
   * Covers a completed Alice write whose UI callback is delayed until Bob is active.
   *
   * <ul>
   *   <li>Given: Alice's cloud write finishes while its presentation update remains queued.
   *   <li>When: Bob logs in before that UI task runs.
   *   <li>Then: Alice retains the saved row but Bob receives neither membership nor profile data.
   * </ul>
   */
  @Test
  void bobLoginBeforeUiPublicationHidesAlicesCompletedSave() {
    final QueueExecutor ui = new QueueExecutor();
    controller(movies, Runnable::run, ui).save(aliceMovie);
    assertEquals(List.of(aliceMovie.getId()), cloud.savedIds(SavedMovieCloudFixture.ALICE));
    switchToBob();
    ui.runNext();
    assertBobsCollectionAndProfileUnchanged();
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
  }

  /**
   * Covers the same session race for removal when both accounts have a matching movie ID.
   *
   * <ul>
   *   <li>Given: Alice and Bob each have the selected provider identity in their own collections.
   *   <li>When: Bob becomes active between the controller check and removal validation.
   *   <li>Then: Bob's movie and Alice's movie both remain in their own cloud collections.
   * </ul>
   */
  @Test
  void bobLoginBeforeRemoveValidationCannotRemoveBobsMovie() throws Exception {
    movies.saveMovie("Alice", bobMovie);
    final List<String> before = cloud.savedIds(SavedMovieCloudFixture.ALICE);
    switchingFactory(movies).remove(bobMovie.getId());
    assertEquals(before, cloud.savedIds(SavedMovieCloudFixture.ALICE));
    assertEquals(List.of(bobMovie.getId()), cloud.savedIds(SavedMovieCloudFixture.ALICE));
    assertBobsCollectionAndProfileUnchanged();
  }

  /**
   * Covers membership lookup in the session-check gap without reading another account's rows.
   *
   * <ul>
   *   <li>Given: Alice submits a lookup for an identity saved only by Bob.
   *   <li>When: Bob logs in immediately before use-case validation.
   *   <li>Then: validation rejects the request before any collection read or membership display.
   * </ul>
   */
  @Test
  void bobLoginBeforeLookupValidationCannotReadBobsSavedMovies() {
    final int[] reads = {0};
    final SavedMoviesDataAccessInterface counted =
        new ForwardingStore(movies) {
          @Override
          public List<Movie> getSavedMovies(String username) {
            reads[0]++;
            return super.getSavedMovies(username);
          }
        };
    switchingFactory(counted).load(bobMovie.getId());
    assertEquals(0, reads[0]);
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
    assertBobsCollectionAndProfileUnchanged();
  }

  private SavedMoviesController switchingFactory(SavedMoviesDataAccessInterface store) {
    final Function<SavedMoviesOutputBoundary, SavedMoviesInputBoundary> factory =
        output -> {
          switchToBob();
          return new SavedMoviesInteractor(store, output);
        };
    return new SavedMoviesController(
        factory, model, profile, cloud.auth()::getCurrentUsername, Runnable::run, Runnable::run);
  }

  private SavedMoviesController controller(
      SavedMoviesDataAccessInterface store, Executor worker, Executor ui) {
    return new SavedMoviesController(
        output -> new SavedMoviesInteractor(store, output),
        model,
        profile,
        cloud.auth()::getCurrentUsername,
        worker,
        ui);
  }

  private void switchToBob() {
    cloud.signIn(SavedMovieCloudFixture.BOB, "Bob");
    profile.getState().setUsername("Bob");
    profile.getState().setSavedMovies(List.of(new MovieResult(bobMovie)));
  }

  private void assertUnchangedAfterRejectedRequest(List<String> before) {
    assertEquals(before, cloud.savedIds(SavedMovieCloudFixture.ALICE));
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.ALICE).isEmpty());
    assertBobsCollectionAndProfileUnchanged();
    assertFalse(model.isLoaded());
    assertFalse(model.isSaved());
    assertTrue(model.getErrorMessage().contains("session changed"));
  }

  private void assertBobsCollectionAndProfileUnchanged() {
    assertEquals(List.of(bobMovie.getId()), cloud.savedIds(SavedMovieCloudFixture.BOB));
    assertEquals(1, profile.getState().getSavedMovies().size());
    assertEquals(bobMovie.getId(), profile.getState().getSavedMovies().get(0).getId());
  }

  private static Movie movie(String id, String title) {
    return new Movie(id, title, 2015, null, List.of(), Double.NaN, "Test metadata");
  }

  private static final class QueueExecutor implements Executor {
    private final Queue<Runnable> tasks = new ArrayDeque<>();

    @Override
    public void execute(Runnable task) {
      tasks.add(task);
    }

    private void runNext() {
      tasks.remove().run();
    }
  }

  private static class ForwardingStore implements SavedMoviesDataAccessInterface {
    private final SavedMoviesDataAccessInterface delegate;

    private ForwardingStore(SavedMoviesDataAccessInterface delegate) {
      this.delegate = delegate;
    }

    @Override
    public String getCurrentUsername() {
      return delegate.getCurrentUsername();
    }

    @Override
    public List<Movie> getSavedMovies(String username) {
      return delegate.getSavedMovies(username);
    }

    @Override
    public void saveMovie(String username, Movie value) {
      delegate.saveMovie(username, value);
    }

    @Override
    public void removeMovie(String username, String movieId) {
      delegate.removeMovie(username, movieId);
    }
  }
}
