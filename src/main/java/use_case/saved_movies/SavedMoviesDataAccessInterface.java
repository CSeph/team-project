package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/** Defines the persistence operations required by saved-movie business rules. */
public interface SavedMoviesDataAccessInterface {

  /**
   * @return active username, or null if nobody is logged in
   */
  String getCurrentUsername();

  /**
   * @param username authenticated username
   * @return saved movie collection
   */
  List<Movie> getSavedMovies(String username);

  /**
   * @param username authenticated username
   * @param movie movie to save
   */
  void saveMovie(String username, Movie movie);

  /**
   * @param username authenticated username
   * @param movieId movie identifier
   */
  void removeMovie(String username, String movieId);
}
