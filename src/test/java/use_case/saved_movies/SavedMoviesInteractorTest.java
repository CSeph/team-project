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

class SavedMoviesInteractorTest {

  @Test
  void selectionSaveAndRemovePresentTheCurrentCollectionWithoutDuplicatingMovies() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    input.load("42");
    assertFalse(output.data.isSaved());
    assertTrue(output.data.getSavedMovies().isEmpty());
    input.save(movie("42", "Minions"));
    input.save(movie("42", "Minions updated"));
    assertTrue(output.data.isSaved());
    assertEquals("Toby", output.data.getUsername());
    assertEquals("42", output.data.getMovieId());
    assertEquals(1, output.data.getSavedMovies().size());
    assertEquals("Minions updated", output.data.getSavedMovies().get(0).getTitle());
    final SavedMoviesOutputData beforeRemove = output.data;
    input.remove("42");
    input.remove("42");
    assertFalse(output.data.isSaved());
    assertTrue(output.data.getSavedMovies().isEmpty());
    assertEquals(1, beforeRemove.getSavedMovies().size());
    assertNull(output.error);
  }

  @Test
  void sessionDeterminesOwnershipInsteadOfAnyUsernameFromTheView() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    input.save(movie("42", "Toby's movie"));
    data.username = "Sarina";
    input.load("42");
    assertEquals("Sarina", output.data.getUsername());
    assertFalse(output.data.isSaved());
    input.save(movie("43", "Sarina's movie"));
    input.remove("42");
    assertEquals("43", output.data.getSavedMovies().get(0).getId());
    data.username = "Toby";
    input.load("42");
    assertTrue(output.data.isSaved());
    assertEquals("Toby's movie", output.data.getSavedMovies().get(0).getTitle());
  }

  @Test
  void loggedOutActionsAreRejectedBeforeReadingOrMutatingStorage() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    for (String loggedOut : new String[] {null, "", "  "}) {
      data.username = loggedOut;
      input.load("42");
      input.save(movie("42", "Minions"));
      input.remove("42");
      assertEquals(SavedMoviesInteractor.NOT_LOGGED_IN_MESSAGE, output.error);
    }
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  @Test
  void missingSelectionIsRejectedBeforeReadingOrMutatingStorage() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    for (String invalid : new String[] {null, "", "  "}) {
      input.load(invalid);
      input.remove(invalid);
      assertEquals(SavedMoviesInteractor.INVALID_MOVIE_MESSAGE, output.error);
    }
    input.save(null);
    assertEquals(SavedMoviesInteractor.INVALID_MOVIE_MESSAGE, output.error);
    assertEquals(0, data.reads);
    assertEquals(0, data.mutations);
    assertNull(output.data);
  }

  @Test
  void persistenceFailuresArePresentedAndDoNotClaimSuccess() {
    final MemoryMovies data = new MemoryMovies();
    final RecordingOutput output = new RecordingOutput();
    final SavedMoviesInputBoundary input = new SavedMoviesInteractor(data, output);
    data.failure = new IllegalStateException("Private storage path");
    input.load("42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    input.save(movie("42", "Minions"));
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    input.remove("42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    data.failure = new IllegalArgumentException("Deleted account");
    input.load("42");
    assertEquals(SavedMoviesInteractor.STORAGE_FAILED_MESSAGE, output.error);
    assertNull(output.data);
  }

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
