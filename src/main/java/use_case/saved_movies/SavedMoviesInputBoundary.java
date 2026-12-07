package use_case.saved_movies;

import entity.movie.Movie;

/** Defines saved-collection operations bound to the account that submitted each request. */
public interface SavedMoviesInputBoundary {

  /**
   * Loads saved-collection membership for the selected movie and request owner.
   *
   * @param username account captured by the controller when the request was submitted
   * @param movieId provider identity selected by the view
   */
  void load(String username, String movieId);

  /**
   * Saves the supplied movie for the request owner.
   *
   * @param username account captured by the controller when Save was clicked
   * @param movie already-loaded movie supplied by the input boundary
   */
  void save(String username, Movie movie);

  /**
   * Removes the selected movie from the request owner's saved collection.
   *
   * @param username account captured by the controller when Remove was clicked
   * @param movieId provider identity selected by the view
   */
  void remove(String username, String movieId);
}
