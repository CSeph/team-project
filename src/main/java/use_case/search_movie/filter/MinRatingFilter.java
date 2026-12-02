package use_case.search_movie.filter;

import entity.movie.Movie;

/**
 * Validates the threshold and compares each available movie rating against it.
 *
 * <ul>
 *   <li>Input: The search controller supplies a minimum score and the interactor supplies
 *       candidates.
 *   <li>Action: Validates the threshold and compares each available movie rating against it.
 *   <li>Output: The search interactor receives a boolean keep/discard decision.
 * </ul>
 *
 * <p>SOLID: OCP adds rating filtering through the existing filter interface.
 *
 * <p>Pattern: Concrete Strategy.
 */
public class MinRatingFilter implements MovieFilter {

  public static final double MAX_RATING = 10.0;

  private final double minRating;

  /**
   * Validates and stores this single filter criterion.
   *
   * <ul>
   *   <li>Input: The search controller supplies the selected minimum score.
   *   <li>Action: Validates and stores this single filter criterion.
   *   <li>Output: The controller adds this strategy to the search request filter list.
   * </ul>
   *
   * <p>SOLID: OCP adds rating filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param minRating finite selected threshold between zero and ten
   */
  public MinRatingFilter(double minRating) {
    if (!Double.isFinite(minRating) || minRating < 0 || minRating > MAX_RATING) {
      throw new IllegalArgumentException("Minimum rating must be between 0 and 10");
    }
    this.minRating = minRating;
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
   * <p>SOLID: OCP adds rating filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @return whether the movie passes this filter strategy
   */
  @Override
  public boolean matches(Movie movie) {
    return movie.getVoteAverage() >= minRating;
  }

  /**
   * Returns the minimum score selected by the controller without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the minimum score selected by the controller.
   *   <li>Action: Returns the minimum score selected by the controller without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the minimum score selected by
   *       the controller.
   * </ul>
   *
   * <p>SOLID: OCP adds rating filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @return minimum score selected by the controller
   */
  public double getMinRating() {
    return minRating;
  }
}
