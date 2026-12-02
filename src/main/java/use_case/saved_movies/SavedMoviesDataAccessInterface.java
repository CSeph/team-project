package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/**
 * Defines persistence needed by saved-movie business rules.
 *
 * <ul>
 *   <li>Input: the saved-movies interactor supplies an existing username and movie metadata.
 *   <li>Action: defines persistence needed by saved-movie business rules.
 *   <li>Output: account-isolated collections return to the interactor.
 * </ul>
 *
 * <p>SOLID: DIP keeps business rules independent of CSV and login implementations. Pattern: Adapter
 * persistence port.
 */
public interface SavedMoviesDataAccessInterface {

  /**
   * Reads the authoritative login session.
   *
   * <ul>
   *   <li>Input: the interactor requests the current session identity.
   *   <li>Action: reads the authoritative login session.
   *   <li>Output: the active username or null returns to the interactor.
   * </ul>
   *
   * <p>SOLID: DIP keeps business rules independent of CSV and login implementations. Pattern:
   * Adapter persistence port.
   *
   * @return the active username or null returns to the interactor
   */
  String getCurrentUsername();

  /**
   * Reads the requested existing account collection.
   *
   * <ul>
   *   <li>Input: the interactor supplies the session username.
   *   <li>Action: reads the requested existing account collection.
   *   <li>Output: immutable movie snapshots return to the interactor.
   * </ul>
   *
   * <p>SOLID: DIP keeps business rules independent of CSV and login implementations. Pattern:
   * Adapter persistence port.
   *
   * @param username existing account name supplied by the application boundary
   * @return immutable movie snapshots return to the interactor
   */
  List<Movie> getSavedMovies(String username);

  /**
   * Stores or replaces one movie within an existing account.
   *
   * <ul>
   *   <li>Input: the interactor supplies the authoritative username and loaded movie.
   *   <li>Action: stores or replaces one movie within an existing account.
   *   <li>Output: a successful write updates that account collection.
   * </ul>
   *
   * <p>SOLID: DIP keeps business rules independent of CSV and login implementations. Pattern:
   * Adapter persistence port.
   *
   * @param username existing account name supplied by the application boundary
   * @param movie already-loaded movie supplied by the input boundary
   */
  void saveMovie(String username, Movie movie);

  /**
   * Removes one provider identity from an existing account.
   *
   * <ul>
   *   <li>Input: the interactor supplies the account name and selected movie ID.
   *   <li>Action: removes one provider identity from an existing account.
   *   <li>Output: the collection excludes that ID after a successful write.
   * </ul>
   *
   * <p>SOLID: DIP keeps business rules independent of CSV and login implementations. Pattern:
   * Adapter persistence port.
   *
   * @param username existing account name supplied by the application boundary
   * @param movieId provider identity selected by the view
   */
  void removeMovie(String username, String movieId);
}
