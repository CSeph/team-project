package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/** Immutable saved collection and selection status passed to a presenter. */
public final class SavedMoviesOutputData {
  private final String username;
  private final String movieId;
  private final boolean saved;
  private final List<Movie> savedMovies;

  /** Creates an independent collection snapshot for one account and selected movie. */
  public SavedMoviesOutputData(
      String username, String movieId, boolean saved, List<Movie> savedMovies) {
    this.username = username;
    this.movieId = movieId;
    this.saved = saved;
    this.savedMovies = List.copyOf(savedMovies);
  }

  public String getUsername() {
    return username;
  }

  public String getMovieId() {
    return movieId;
  }

  public boolean isSaved() {
    return saved;
  }

  public List<Movie> getSavedMovies() {
    return savedMovies;
  }
}
