package use_case.movie_details;

import entity.movie.Movie;

/**
 * Defines metadata/report retrieval without selecting HTTP or an API implementation.
 *
 * <ul>
 *   <li>Input: The details interactor supplies a validated movie identity.
 *   <li>Action: Defines metadata/report retrieval without selecting HTTP or an API implementation.
 *   <li>Output: A provider adapter returns a movie entity to the details interactor.
 * </ul>
 *
 * <p>SOLID: DIP keeps details rules independent of an external provider.
 *
 * <p>Pattern: Data-access port implemented by an Adapter.
 */
public interface MovieDetailsDataAccessInterface {
  /**
   * Retrieves that movie and any available source trigger reports.
   *
   * <ul>
   *   <li>Input: The details interactor supplies a validated provider identity.
   *   <li>Action: Retrieves that movie and any available source trigger reports.
   *   <li>Output: The interactor receives an immutable movie entity or a typed data-access failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps details rules independent of an external provider.
   *
   * <p>Pattern: Data-access port implemented by an Adapter.
   *
   * @param id provider identity supplied by the selecting caller
   * @return the selected movie entity and its available source reports
   */
  Movie getMovie(String id);
}
