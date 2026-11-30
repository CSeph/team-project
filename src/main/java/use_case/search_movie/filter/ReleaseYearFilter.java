package use_case.search_movie.filter;

import entity.movie.Movie;

/**
 * Matches candidates released in the selected year.
 *
 * <ul>
 *   <li>Input: The search controller supplies a positive year and the interactor supplies
 *       candidates.
 *   <li>Action: Matches candidates released in the selected year.
 *   <li>Output: The search interactor receives a boolean keep/discard decision.
 * </ul>
 *
 * <p>SOLID: OCP adds year filtering through the existing filter interface.
 *
 * <p>Pattern: Concrete Strategy.
 */
public class ReleaseYearFilter implements MovieFilter {

  private final int year;

  /**
   * Validates and stores this single filter criterion.
   *
   * <ul>
   *   <li>Input: The search controller supplies the selected release year.
   *   <li>Action: Validates and stores this single filter criterion.
   *   <li>Output: The controller adds this strategy to the search request filter list.
   * </ul>
   *
   * <p>SOLID: OCP adds year filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param year positive release year selected by the search controls
   */
  public ReleaseYearFilter(int year) {
    if (year <= 0) {
      throw new IllegalArgumentException("Release year must be positive");
    }
    this.year = year;
  }

  /**
   * Applies only this filter criterion to the candidate metadata.
   *
   * <ul>
   *   <li>Input: The search interactor supplies one candidate movie.
   *   <li>Action: Applies only this filter criterion to the candidate metadata.
   *   <li>Output: The interactor receives whether the candidate passes this Strategy.
   * </ul>
   *
   * <p>SOLID: OCP adds year filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @return whether the movie passes this filter strategy
   */
  @Override
  public boolean matches(Movie movie) {
    return movie.getReleaseYear() == year;
  }

  /**
   * Returns the release year selected by the controller without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the release year selected by the controller.
   *   <li>Action: Returns the release year selected by the controller without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the release year selected by the
   *       controller.
   * </ul>
   *
   * <p>SOLID: OCP adds year filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @return release year selected by the controller
   */
  public int getYear() {
    return year;
  }
}
