package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/** Carries an immutable saved-collection presentation snapshot. */
public final class SavedMoviesOutputData {
  private final String username;
  private final String movieId;
  private final boolean saved;
  private final List<Movie> savedMovies;

  /**
   * Creates an outcome with an immutable saved-movie collection.
   *
   * @param username existing account name supplied by the application boundary
   * @param movieId provider identity selected by the view
   * @param saved committed membership of the selected identity
   * @param savedMovies collection snapshots supplied by the interactor
   * @throws NullPointerException if savedMovies or one of its movies is null
   */
  public SavedMoviesOutputData(
      String username, String movieId, boolean saved, List<Movie> savedMovies) {
    this.username = username;
    this.movieId = movieId;
    this.saved = saved;
    this.savedMovies = List.copyOf(savedMovies);
  }

  /**
   * Returns the account that owns this outcome.
   *
   * @return the account that owns this outcome
   */
  public String getUsername() {
    return username;
  }

  /**
   * Returns the selected movie's provider identifier.
   *
   * @return the selected provider movie identifier
   */
  public String getMovieId() {
    return movieId;
  }

  /**
   * Indicates whether the selected movie belongs to the saved collection.
   *
   * @return whether the selected movie belongs to the saved collection
   */
  public boolean isSaved() {
    return saved;
  }

  /**
   * Returns the immutable saved-movie collection snapshot.
   *
   * @return the immutable saved-movie collection snapshot
   */
  public List<Movie> getSavedMovies() {
    return savedMovies;
  }
}
