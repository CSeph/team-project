package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Loads and edits the active account's saved movies through application-owned boundaries. */
public class SavedMoviesInteractor implements SavedMoviesInputBoundary {
  public static final String NOT_LOGGED_IN_MESSAGE = "Please log in to manage saved movies.";
  public static final String INVALID_MOVIE_MESSAGE = "Please select a movie first.";
  public static final String STORAGE_FAILED_MESSAGE =
      "Your saved movies could not be loaded or updated. Please try again.";

  private final SavedMoviesDataAccessInterface savedMoviesDataAccess;
  private final SavedMoviesOutputBoundary presenter;

  /** Connects the saved collection to its persistence and presentation boundaries. */
  public SavedMoviesInteractor(
      SavedMoviesDataAccessInterface savedMoviesDataAccess, SavedMoviesOutputBoundary presenter) {
    this.savedMoviesDataAccess = Objects.requireNonNull(savedMoviesDataAccess);
    this.presenter = Objects.requireNonNull(presenter);
  }

  @Override
  public void load(String movieId) {
    execute(movieId, username -> {});
  }

  @Override
  public void save(Movie movie) {
    execute(
        movie == null ? null : movie.getId(),
        username -> savedMoviesDataAccess.saveMovie(username, movie));
  }

  @Override
  public void remove(String movieId) {
    execute(movieId, username -> savedMoviesDataAccess.removeMovie(username, movieId));
  }

  private void execute(String movieId, Consumer<String> mutation) {
    final SavedMoviesOutputData outputData;
    try {
      final String username = savedMoviesDataAccess.getCurrentUsername();
      if (username == null || username.isBlank()) {
        presenter.prepareFailView(NOT_LOGGED_IN_MESSAGE);
        return;
      }
      if (movieId == null || movieId.isBlank()) {
        presenter.prepareFailView(INVALID_MOVIE_MESSAGE);
        return;
      }
      mutation.accept(username);
      final List<Movie> movies = savedMoviesDataAccess.getSavedMovies(username);
      final boolean saved = movies.stream().anyMatch(movie -> movieId.equals(movie.getId()));
      outputData = new SavedMoviesOutputData(username, movieId, saved, movies);
    } catch (IllegalArgumentException | IllegalStateException exception) {
      presenter.prepareFailView(STORAGE_FAILED_MESSAGE);
      return;
    }
    presenter.prepareSuccessView(outputData);
  }
}
