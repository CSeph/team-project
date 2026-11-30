package use_case.search_movie.filter;

import entity.movie.Movie;

/**
 * Defines one interchangeable decision about whether that movie remains in the results.
 *
 * <ul>
 *   <li>Input: The search interactor supplies a candidate movie to each selected filter.
 *   <li>Action: Defines one interchangeable decision about whether that movie remains in the
 *       results.
 *   <li>Output: A boolean decision returns to the interactor that combines all selected filters.
 * </ul>
 *
 * <p>SOLID: OCP allows another filter without changing the search interactor.
 *
 * <p>Pattern: Strategy interface.
 */
public interface MovieFilter {

  /**
   * Applies the implementing filter strategy to this movie.
   *
   * <ul>
   *   <li>Input: The search interactor supplies one provider candidate.
   *   <li>Action: Applies the implementing filter strategy to this movie.
   *   <li>Output: The interactor receives the boolean used when combining every selected filter.
   * </ul>
   *
   * <p>SOLID: OCP allows another filter without changing the search interactor.
   *
   * <p>Pattern: Strategy interface.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @return whether the movie passes this filter strategy
   */
  boolean matches(Movie movie);
}
