package use_case.saved_movies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/**
 * Documents saved-movie scenarios through the application boundaries and presentation controls.
 *
 * <ul>
 *   <li>Given: explicit account context and deterministic provider or UI fixtures.
 *   <li>When: the tested operation or failure is submitted through the production boundary.
 *   <li>Then: assertions verify account isolation, committed state, and safe presentation.
 * </ul>
 */
class SavedMoviesInteractorTest {

  /**
   * Scenario: an active account and an empty saved collection.
   *
   * <ul>
   *   <li>Given: an active account and an empty saved collection.
   *   <li>When: membership is loaded, a movie is saved twice, and then removed twice.
   *   <li>Then: updates remain idempotent and each output reflects the committed collection.
   * </ul>
   */
  @Test
  void selectionSaveAndRemovePresentTheCurrentCollectionWithoutDuplicatingMovies() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    input.load(data.username, "42");
    assertFalse(output.data.isSaved());
    assertTrue(output.data.getSavedMovies().isEmpty());
    input.save(data.username, movie("42", "Minions"));
    input.save(data.username, movie("42", "Minions updated"));
    assertTrue(output.data.isSaved());
    assertEquals("Toby", output.data.getUsername());
    assertEquals("42", output.data.getMovieId());
    assertEquals(1, output.data.getSavedMovies().size());
    assertEquals("Minions updated", output.data.getSavedMovies().get(0).getTitle());
    final SavedMoviesOutputData beforeRemove = output.data;
    input.remove(data.username, "42");
    input.remove(data.username, "42");
    assertFalse(output.data.isSaved());
    assertTrue(output.data.getSavedMovies().isEmpty());
    assertEquals(1, beforeRemove.getSavedMovies().size());
    assertNull(output.error);
  }

  /**
   * Scenario: two active-session choices with separate movie selections.
   *
   * <ul>
   *   <li>Given: two active-session choices with separate movie selections.
   *   <li>When: each input explicitly names the account captured by its caller.
   *   <li>Then: saved membership remains isolated when the active account changes.
   * </ul>
   */
  @Test
  void submittedOwnerKeepsEachAccountsCollectionSeparate() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    input.save(data.username, movie("42", "Toby's movie"));
    data.username = "Sarina";
    input.load(data.username, "42");
    assertEquals("Sarina", output.data.getUsername());
    assertFalse(output.data.isSaved());
    input.save(data.username, movie("43", "Sarina's movie"));
    input.remove(data.username, "42");
    assertEquals("43", output.data.getSavedMovies().get(0).getId());
    data.username = "Toby";
    input.load(data.username, "42");
    assertTrue(output.data.isSaved());
    assertEquals("Toby's movie", output.data.getSavedMovies().get(0).getTitle());
  }

  /**
   * Covers a request captured for Alice that reaches validation after Bob becomes active.
   *
   * <ul>
   *   <li>Given: Bob is the current session but the request still carries Alice's owner name.
   *   <li>When: Alice's lookup, save, and removal are submitted to the input boundary.
   *   <li>Then: each request fails before a collection read or mutation can target Bob.
   * </ul>
   */
  @Test
  void alicesRequestIsRejectedWhenBobIsTheActiveAccount() {
    final MemoryMovies data = new MemoryMovies();
    data.username = "Bob";
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    input.load("Alice", "42");
    assertEquals(SavedMoviesInteractor.SESSION_CHANGED_MESSAGE, output.error);
    input.save("Alice", movie("42", "Alice's selected movie"));
    assertEquals(SavedMoviesInteractor.SESSION_CHANGED_MESSAGE, output.error);
    input.remove("Alice", "42");
    assertEquals(SavedMoviesInteractor.SESSION_CHANGED_MESSAGE, output.error);
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  /**
   * Covers an anonymous action that is delayed until a different account is logged in.
   *
   * <ul>
   *   <li>Given: a request captured no valid owner, even though an account is now active.
   *   <li>When: null, empty, and whitespace owners are supplied to each collection operation.
   *   <li>Then: none can acquire the later account's identity or access its collection.
   * </ul>
   */
  @Test
  void missingCapturedOwnerCannotUseAnAccountThatLoggedInLater() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    for (String owner : new String[] {null, "", "  "}) {
      input.load(owner, "42");
      input.save(owner, movie("42", "Selected movie"));
      input.remove(owner, "42");
      assertEquals(SavedMoviesInteractor.NOT_LOGGED_IN_MESSAGE, output.error);
    }
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  /**
   * Scenario: the current account is null, empty, or whitespace.
   *
   * <ul>
   *   <li>Given: the current account is null, empty, or whitespace.
   *   <li>When: lookup, save, and removal are requested.
   *   <li>Then: the login error is returned before collection reads or writes.
   * </ul>
   */
  @Test
  void loggedOutActionsAreRejectedBeforeReadingOrMutatingStorage() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    for (String loggedOut : new String[] {null, "", "  "}) {
      data.username = loggedOut;
      input.load(data.username, "42");
      input.save(data.username, movie("42", "Minions"));
      input.remove(data.username, "42");
      assertEquals(SavedMoviesInteractor.NOT_LOGGED_IN_MESSAGE, output.error);
    }
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  /**
   * Scenario: a valid account with a missing or blank movie selection.
   *
   * <ul>
   *   <li>Given: a valid account with a missing or blank movie selection.
   *   <li>When: each operation receives invalid selection input.
   *   <li>Then: validation fails without a collection read, mutation, or success output.
   * </ul>
   */
  @Test
  void missingSelectionIsRejectedBeforeReadingOrMutatingStorage() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    for (String invalid : new String[] {null, "", "  "}) {
      input.load(data.username, invalid);
      input.remove(data.username, invalid);
      assertEquals(SavedMoviesInteractor.INVALID_MOVIE_MESSAGE, output.error);
    }
    input.save(data.username, null);
    assertEquals(SavedMoviesInteractor.INVALID_MOVIE_MESSAGE, output.error);
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  /**
   * Scenario: a provider that fails with storage or invalid-account exceptions.
   *
   * <ul>
   *   <li>Given: a provider that fails with storage or invalid-account exceptions.
   *   <li>When: lookup, save, and removal attempt to access that provider.
   *   <li>Then: only the safe failure message is presented and no success is claimed.
   * </ul>
   */
  @Test
  void persistenceFailuresArePresentedAndDoNotClaimSuccess() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    data.failure = new IllegalStateException("Private storage path");
    input.load(data.username, "42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    input.save(data.username, movie("42", "Minions"));
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    input.remove(data.username, "42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    data.failure = new IllegalArgumentException("Deleted account");
    input.load(data.username, "42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    assertNull(output.data);
  }

  /**
   * Scenario: a backend reports the API's missing-movie result during a saved-movie operation.
   *
   * <ul>
   *   <li>Input: a valid account and a port raising MovieNotFoundException for the selected movie.
   *   <li>Action: submit lookup, save, or removal through its input boundary.
   *   <li>Output: the specific missing-movie failure view is prepared and no success is presented.
   * </ul>
   *
   * @param operation saved-movie operation which encounters the typed provider failure
   */
  @ParameterizedTest
  @ValueSource(strings = {"load", "save", "remove"})
  void providerMovieNotFoundPreparesTheSpecificFailureView(String operation) {
    final MemoryMovies data = new MemoryMovies();
    data.failure = new MovieNotFoundException();
    final RecordingOutput output = new RecordingOutput();

    request(new SavedMoviesInteractor(data, output), data.username, operation);

    assertEquals(SavedMoviesInteractor.MOVIE_NOT_FOUND_MESSAGE, output.error);
    assertNull(output.data);
  }

  /**
   * Scenario: provider and IO failures must reach the application failure view without diagnostics.
   *
   * <ul>
   *   <li>Input: a port reporting a provider exception or an adapter-wrapped checked/unchecked IO
   *       failure.
   *   <li>Action: submit lookup, save, and removal through the saved-movie input boundary.
   *   <li>Output: each operation presents only the safe storage message and claims no success.
   * </ul>
   *
   * @param failure typed provider or storage failure reported by the port
   */
  @ParameterizedTest
  @MethodSource("backendFailures")
  void providerAndIoFailuresPrepareTheSafeStorageFailureView(RuntimeException failure) {
    final MemoryMovies data = new MemoryMovies();
    data.failure = failure;
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInteractor input = new SavedMoviesInteractor(data, output);

    for (String operation : List.of("load", "save", "remove")) {
      request(input, data.username, operation);
      assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
      assertFalse(output.error.contains("private"));
      assertNull(output.data);
    }
  }

  /**
   * Scenario: a storage adapter returns normally after Save without actually storing the movie.
   *
   * <ul>
   *   <li>Input: an active account and a port whose write is silently ignored.
   *   <li>Action: save the loaded movie and inspect the returned account collection.
   *   <li>Output: the failed membership postcondition raises a failure view instead of success.
   * </ul>
   */
  @Test
  void saveCannotClaimSuccessWhenTheMovieIsMissingFromTheResultingCollection() {
    final MemoryMovies data = new MemoryMovies();
    data.ignoreMutations = true;
    final RecordingOutput output = new RecordingOutput();

    new SavedMoviesInteractor(data, output).save(data.username, movie("42", "Minions"));

    assertEquals(1, data.mutations);
    assertEquals(1, data.reads);
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    assertNull(output.data);
  }

  /**
   * Scenario: a storage adapter returns normally after Remove while the movie remains saved.
   *
   * <ul>
   *   <li>Input: a saved movie and a port which silently ignores removals.
   *   <li>Action: remove that movie through the application input boundary.
   *   <li>Output: the remaining membership raises a failure view instead of a false removal
   *       success.
   * </ul>
   */
  @Test
  void removalCannotClaimSuccessWhenTheMovieRemainsInTheCollection() {
    final MemoryMovies data = new MemoryMovies();
    data.saveMovie(data.username, movie("42", "Minions"));
    data.ignoreMutations = true;
    final RecordingOutput output = new RecordingOutput();

    new SavedMoviesInteractor(data, output).remove(data.username, "42");

    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    assertNull(output.data);
    assertEquals("42", data.getSavedMovies(data.username).get(0).getId());
  }

  /**
   * Scenario: a completed mutation cannot be confirmed because its collection read fails.
   *
   * <ul>
   *   <li>Input: a valid account and a port whose mutation succeeds but read-back raises
   *       IOException.
   *   <li>Action: submit Save or Remove through the input boundary.
   *   <li>Output: the safe storage failure view is prepared and unconfirmed success is not claimed.
   * </ul>
   *
   * @param operation mutation whose follow-up collection read fails
   */
  @ParameterizedTest
  @ValueSource(strings = {"save", "remove"})
  void readBackIoFailureAfterMutationDoesNotPresentUnconfirmedSuccess(String operation) {
    final MemoryMovies data = new MemoryMovies();
    data.readFailure =
        new IllegalStateException("private storage", new IOException("private path"));
    final RecordingOutput output = new RecordingOutput();

    request(new SavedMoviesInteractor(data, output), data.username, operation);

    assertEquals(1, data.mutations);
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    assertNull(output.data);
  }

  /**
   * Scenario: malformed saved collections must produce a failure view rather than a null-pointer
   * error.
   *
   * <ul>
   *   <li>Input: a null collection, null movie, duplicated movie ID, or invalid provider identity.
   *   <li>Action: submit lookup, Save, and Remove against that reported collection.
   *   <li>Output: each operation reports storage failure without throwing or presenting success.
   * </ul>
   *
   * @param collection malformed port response supplied by the fixture
   */
  @ParameterizedTest
  @MethodSource("invalidCollections")
  void malformedCollectionResultsPrepareFailureViewsInsteadOfEscaping(List<Movie> collection) {
    final MemoryMovies data = new MemoryMovies();
    data.overrideCollection = true;
    data.returnedCollection = collection;
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInteractor input = new SavedMoviesInteractor(data, output);

    for (String operation : List.of("load", "save", "remove")) {
      request(input, data.username, operation);
      assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
      assertNull(output.data);
    }
  }

  /**
   * Scenario: a mutable list passed into saved-movie output construction.
   *
   * <ul>
   *   <li>Given: a mutable list passed into saved-movie output construction.
   *   <li>When: the source list is cleared and the returned list is edited.
   *   <li>Then: the output retains its original movie and rejects external mutation.
   * </ul>
   */
  @Test
  void outputCollectionIsAnIndependentReadOnlySnapshot() {
    final List<Movie> source = new ArrayList<>();
    source.add(movie("42", "Minions"));
    final SavedMoviesOutputData output = new SavedMoviesOutputData("Toby", "42", true, source);
    source.clear();
    assertEquals(1, output.getSavedMovies().size());
    assertThrows(UnsupportedOperationException.class, () -> output.getSavedMovies().clear());
  }

  private static Movie movie(String id, String title) {
    return new Movie(id, title, 2015, null, List.of("Animation"), Double.NaN, "Description");
  }

  private static void request(SavedMoviesInputBoundary input, String username, String operation) {
    switch (operation) {
      case "load":
        input.load(username, "42");
        break;
      case "save":
        input.save(username, movie("42", "Minions"));
        break;
      case "remove":
        input.remove(username, "42");
        break;
      default:
        throw new IllegalArgumentException("Unknown test operation.");
    }
  }

  private static Stream<RuntimeException> backendFailures() {
    return Stream.of(
        new MovieDataAccessException("private provider diagnostics"),
        new MovieDataAccessException("private API connection", new IOException("private address")),
        new IllegalStateException("private CSV path", new IOException("private storage")),
        new IllegalStateException(
            "private storage", new UncheckedIOException(new IOException("private storage"))));
  }

  private static Stream<Arguments> invalidCollections() {
    return Stream.of(
        Arguments.of((Object) null),
        Arguments.of(Arrays.asList((Movie) null)),
        Arguments.of(List.of(movie("42", "First"), movie("42", "Duplicate"))),
        Arguments.of(List.of(invalidIdentity(null))),
        Arguments.of(List.of(invalidIdentity("  "))));
  }

  private static Movie invalidIdentity(String id) {
    return new Movie("42", "Malformed provider movie", 2015, null, List.of(), Double.NaN, "") {
      @Override
      public String getId() {
        return id;
      }
    };
  }

  private static final class RecordingOutput implements SavedMoviesOutputBoundary {
    private SavedMoviesOutputData data;
    private String error;

    @Override
    public void prepareSuccessView(SavedMoviesOutputData outputData) {
      data = outputData;
      error = null;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }

  private static final class MemoryMovies implements SavedMoviesDataAccessInterface {
    private final Map<String, Map<String, Movie>> movies = new LinkedHashMap<>();
    private String username = "Toby";
    private int reads;
    private int mutations;
    private RuntimeException failure;
    private RuntimeException readFailure;
    private boolean ignoreMutations;
    private boolean overrideCollection;
    private List<Movie> returnedCollection;

    @Override
    public String getCurrentUsername() {
      return username;
    }

    @Override
    public List<Movie> getSavedMovies(String name) {
      checkFailure();
      if (readFailure != null) {
        throw readFailure;
      }
      reads++;
      if (overrideCollection) {
        return returnedCollection;
      }
      return new ArrayList<>(movies.getOrDefault(name, Map.of()).values());
    }

    @Override
    public void saveMovie(String name, Movie movie) {
      checkFailure();
      mutations++;
      if (ignoreMutations) {
        return;
      }
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).put(movie.getId(), movie);
    }

    @Override
    public void removeMovie(String name, String movieId) {
      checkFailure();
      mutations++;
      if (ignoreMutations) {
        return;
      }
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).remove(movieId);
    }

    private void checkFailure() {
      if (failure != null) {
        throw failure;
      }
    }
  }
}
