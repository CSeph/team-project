package use_case.saved_movies;

import entity.movie.Movie;

/**
 * Defines the active account saved-collection operations.
 *
 * <ul>
 *   <li>Input: UI controllers submit selected movie identifiers or loaded movie snapshots.
 *   <li>Action: defines the active account saved-collection operations.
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
   *   <li>Input: a controller supplies the selected movie ID.
   *   <li>Action: loads membership for the selected movie.
   *   <li>Output: the output boundary receives saved status and the current collection.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param movieId provider identity selected by the view
   */
  void load(String movieId);

  /**
   * Saves the currently displayed movie for the active account.
   *
   * <ul>
   *   <li>Input: a controller supplies the immutable movie already loaded by the API.
   *   <li>Action: saves the currently displayed movie for the active account.
   *   <li>Output: the output boundary receives the committed collection without another API call.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param movie already-loaded movie supplied by the input boundary
   */
  void save(Movie movie);

  /**
   * Removes a movie from the active account collection.
   *
   * <ul>
   *   <li>Input: the details button or a saved profile card supplies its movie ID.
   *   <li>Action: removes a movie from the active account collection.
   *   <li>Output: the output boundary receives the collection after idempotent removal.
   * </ul>
   *
   * <p>SOLID: ISP exposes only collection operations to views. Pattern: Adapter input port.
   *
   * @param movieId provider identity selected by the view
   */
  void remove(String movieId);
}
