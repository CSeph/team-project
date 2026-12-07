package use_case.saved_movies;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/** Coordinates saved-movie membership and edits for the active account. */
public class SavedMoviesInteractor implements SavedMoviesInputBoundary {
  public static final String NOT_LOGGED_IN_MESSAGE = "Please log in to manage saved movies.";
  public static final String INVALID_MOVIE_MESSAGE = "Please select a movie first.";
  public static final String MOVIE_NOT_FOUND_MESSAGE =
      "The selected movie could not be found. Please search again.";
  public static final String SESSION_CHANGED_MESSAGE =
      "Your account session changed. Please reopen the movie.";
  public static final String STORAGE_FAILED_MESSAGE =
      "Your saved movies could not be loaded or updated. Please try again.";

  private final SavedMoviesDataAccessInterface savedMoviesDataAccess;
  private final SavedMoviesOutputBoundary presenter;

  /**
   * Creates an interactor with persistence and presentation boundaries.
   *
   * @param savedMoviesDataAccess application persistence and session boundary
   * @param presenter application output boundary updated after an operation
   * @throws NullPointerException if either injected boundary is null
   */
  public SavedMoviesInteractor(
      SavedMoviesDataAccessInterface savedMoviesDataAccess, SavedMoviesOutputBoundary presenter) {
    this.savedMoviesDataAccess = Objects.requireNonNull(savedMoviesDataAccess);
    this.presenter = Objects.requireNonNull(presenter);
  }

  /**
   * Loads saved-collection membership after validating the request owner and movie identifier.
   *
   * @param username account captured when the selection was submitted
   * @param movieId provider identity selected by the view
   */
  @Override
  public void load(String username, String movieId) {
    execute(username, movieId, null, () -> {});
  }

  /**
   * Saves a movie for the active request owner and verifies its saved membership.
   *
   * @param username account captured when Save was clicked
   * @param movie already-loaded movie supplied by the input boundary
   */
  @Override
  public void save(String username, Movie movie) {
    execute(
        username,
        movie == null ? null : movie.getId(),
        true,
        () -> savedMoviesDataAccess.saveMovie(username, movie));
  }

  /**
   * Removes a movie for the active request owner and verifies its absence.
   *
   * @param username account captured when Remove was clicked
   * @param movieId provider identity selected by the view
   */
  @Override
  public void remove(String username, String movieId) {
    execute(username, movieId, false, () -> savedMoviesDataAccess.removeMovie(username, movieId));
  }

  /**
   * Validates the request, applies its operation, and presents a verified collection or failure.
   *
   * @param username immutable request owner captured by the controller, not a fresh session lookup
   * @param movieId provider identity selected by the view
   * @param expectedMembership required result for a save/removal, or null for a read-only lookup
   * @param mutation validated collection operation selected by the input method
   */
  private void execute(
      String username, String movieId, Boolean expectedMembership, Runnable mutation) {
    final SavedMoviesOutputData outputData;
    try {
      final String activeUsername = savedMoviesDataAccess.getCurrentUsername();
      if (username == null
          || username.isBlank()
          || activeUsername == null
          || activeUsername.isBlank()) {
        presenter.prepareFailView(NOT_LOGGED_IN_MESSAGE);
        return;
      }
      if (!username.equals(activeUsername)) {
        presenter.prepareFailView(SESSION_CHANGED_MESSAGE);
        return;
      }
      if (movieId == null || movieId.isBlank()) {
        presenter.prepareFailView(INVALID_MOVIE_MESSAGE);
        return;
      }
      mutation.run();
      final List<Movie> movies = collectionSnapshot(username);
      final boolean saved = movies.stream().anyMatch(movie -> movieId.equals(movie.getId()));
      if (expectedMembership != null && expectedMembership != saved) {
        throw new IllegalStateException(
            "Saved movie membership does not match the completed edit.");
      }
      outputData = new SavedMoviesOutputData(username, movieId, saved, movies);
    } catch (MovieNotFoundException exception) {
      presenter.prepareFailView(MOVIE_NOT_FOUND_MESSAGE);
      return;
    } catch (MovieDataAccessException
        | IllegalArgumentException
        | IllegalStateException exception) {
      presenter.prepareFailView(STORAGE_FAILED_MESSAGE);
      return;
    }
    presenter.prepareSuccessView(outputData);
  }

  /**
   * Validates an account's saved movies and returns an immutable collection snapshot.
   *
   * @param username captured owner whose collection is requested
   * @return validated immutable movie snapshots
   * @throws IllegalStateException if the port returns an invalid collection
   */
  private List<Movie> collectionSnapshot(String username) {
    final List<Movie> movies = savedMoviesDataAccess.getSavedMovies(username);
    if (movies == null) {
      throw new IllegalStateException("The saved movie collection is missing.");
    }
    final List<Movie> snapshot = new ArrayList<>();
    final Set<String> identities = new HashSet<>();
    for (Movie movie : movies) {
      if (movie == null
          || movie.getId() == null
          || movie.getId().isBlank()
          || !identities.add(movie.getId())) {
        throw new IllegalStateException("The saved movie collection contains invalid identities.");
      }
      snapshot.add(movie);
    }
    return List.copyOf(snapshot);
  }
}
