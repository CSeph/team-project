package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/**
 * Defines the persistence operations required by saved-movie business rules.
 *
 * <p>Implementations may use CSV files, a database, or another storage system. The username is
 * supplied by the application's authenticated session.
 *
 * <p>SOLID: DIP keeps business rules independent of persistence implementations.
 */
public interface SavedMoviesDataAccessInterface {

  /**
   * Gets the username of the currently authenticated user.
   *
   * @return active username, or null if nobody is logged in
   */
  String getCurrentUsername();

  /**
   * Retrieves the saved movies belonging to a user.
   *
   * @param username authenticated username
   * @return saved movie collection
   */
  List<Movie> getSavedMovies(String username);

  /**
   * Saves or replaces a movie in a user's collection.
   *
   * @param username authenticated username
   * @param movie movie to save
   */
  void saveMovie(String username, Movie movie);

  /**
   * Removes a movie from a user's collection.
   *
   * @param username authenticated username
   * @param movieId movie identifier
   */
  void removeMovie(String username, String movieId);
}
