package use_case.saved_movies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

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

    @Override
    public String getCurrentUsername() {
      return username;
    }

    @Override
    public List<Movie> getSavedMovies(String name) {
      checkFailure();
      reads++;
      return new ArrayList<>(movies.getOrDefault(name, Map.of()).values());
    }

    @Override
    public void saveMovie(String name, Movie movie) {
      checkFailure();
      mutations++;
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).put(movie.getId(), movie);
    }

    @Override
    public void removeMovie(String name, String movieId) {
      checkFailure();
      mutations++;
      movies.computeIfAbsent(name, key -> new LinkedHashMap<>()).remove(movieId);
    }

    private void checkFailure() {
      if (failure != null) {
        throw failure;
      }
    }
  }
}
