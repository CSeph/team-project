package use_case.saved_movies;

import entity.movie.Movie;

/**
 * Defines saved-collection operations bound to the account that submitted each request.
 *
 * <ul>
 *   <li>Input: controllers supply the username captured at the click and a movie selection.
 *   <li>Action: keeps that account attached to the request while asynchronous work is pending.
 *   <li>Output: validated changes and membership status return through the output boundary.
 * </ul>
 *
 * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
 */
public interface SavedMoviesInputBoundary {

  /**
   * Loads membership for the selected movie.
   *
   * <ul>
   *   <li>Input: a controller supplies its captured username and the selected movie ID.
   *   <li>Action: loads membership for the selected movie.
   *   <li>Output: the output boundary receives saved status and the current collection.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param username account captured by the controller when the request was submitted
   * @param movieId provider identity selected by the view
   */
  void load(String username, String movieId);

  /**
   * Saves the currently displayed movie for the account that submitted the request.
   *
   * <ul>
   *   <li>Input: a controller supplies its captured username and already-loaded immutable movie.
   *   <li>Action: validates the session without changing the request's owner to a later account.
   *   <li>Output: the output boundary receives the committed collection without another API call.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param username account captured by the controller when Save was clicked
   * @param movie already-loaded movie supplied by the input boundary
   */
  void save(String username, Movie movie);

  /**
   * Removes a movie from the collection belonging to the account that submitted the request.
   *
   * <ul>
   *   <li>Input: the controller supplies its captured username and a selected saved movie ID.
   *   <li>Action: removes a movie from the active account collection.
   *   <li>Output: the output boundary receives the collection after idempotent removal.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param username account captured by the controller when Remove was clicked
   * @param movieId provider identity selected by the view
   */
  void remove(String username, String movieId);
}
