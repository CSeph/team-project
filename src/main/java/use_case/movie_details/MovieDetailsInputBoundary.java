package use_case.movie_details;

/**
 * Defines the application operation for loading one selected movie.
 *
 * <ul>
 *   <li>Input: A movie-selection controller or the JSON adapter supplies a search-result identity.
 *   <li>Action: Defines the application operation for loading one selected movie.
 *   <li>Output: The implementing interactor sends metadata or failure through the details output
 *       port.
 * </ul>
 *
 * <p>SOLID: DIP keeps selecting views independent of the details implementation.
 *
 * <p>Pattern: Input port in the Adapter structure; asynchronous callers can use Decorator.
 */
public interface MovieDetailsInputBoundary {
  /**
   * Validates the identity, retrieves the movie, and verifies that the response matches.
   *
   * <ul>
   *   <li>Input: A selecting controller or JSON facade supplies an identity returned by search.
   *   <li>Action: Validates the identity, retrieves the movie, and verifies that the response
   *       matches.
   *   <li>Output: The details output boundary receives a movie DTO or a coded failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps selecting views independent of the details implementation.
   *
   * <p>Pattern: Input port in the Adapter structure; asynchronous callers can use Decorator.
   *
   * @param id provider identity supplied by the selecting caller
   */
  void execute(String id);
}
