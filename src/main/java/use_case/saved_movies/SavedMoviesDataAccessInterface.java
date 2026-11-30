package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/** Persistence and session information required by the saved movies use case. */
public interface SavedMoviesDataAccessInterface {

  /** Returns the active username, or null when logged out. */
  String getCurrentUsername();

  /** Returns immutable movie snapshots belonging to the requested account. */
  List<Movie> getSavedMovies(String username);

  /** Saves or replaces a movie by its provider identifier within one account. */
  void saveMovie(String username, Movie movie);

  /** Removes a movie by its provider identifier within one account. */
  void removeMovie(String username, String movieId);
}
