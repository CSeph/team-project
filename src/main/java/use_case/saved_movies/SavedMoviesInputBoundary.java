package use_case.saved_movies;

import entity.movie.Movie;

/** Defines saved-collection operations bound to the account that submitted each request. */
public interface SavedMoviesInputBoundary {

  /**
   * @param username account captured by the controller when the request was submitted
   * @param movieId provider identity selected by the view
   */
  void load(String username, String movieId);

  /**
   * @param username account captured by the controller when Save was clicked
   * @param movie already-loaded movie supplied by the input boundary
   */
  void save(String username, Movie movie);

  /**
   * @param username account captured by the controller when Remove was clicked
   * @param movieId provider identity selected by the view
   */
  void remove(String username, String movieId);
}
