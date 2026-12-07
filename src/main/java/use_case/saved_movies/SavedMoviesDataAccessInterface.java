package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/** Defines the persistence operations required by saved-movie business rules. */
public interface SavedMoviesDataAccessInterface {

  /**
   * Returns the username for the active session.
   *
   * @return active username, or null if nobody is logged in
   */
  String getCurrentUsername();

  /**
   * Returns the saved movies for an account.
   *
   * @param username authenticated username
   * @return saved movie collection
   */
  List<Movie> getSavedMovies(String username);

  /**
   * Saves a movie to an account's collection.
   *
   * @param username authenticated username
   * @param movie movie to save
   */
  void saveMovie(String username, Movie movie);

  /**
   * Removes a movie from an account's collection by identifier.
   *
   * @param username authenticated username
   * @param movieId movie identifier
   */
  void removeMovie(String username, String movieId);
}
