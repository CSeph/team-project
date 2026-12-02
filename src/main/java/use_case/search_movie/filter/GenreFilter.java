package use_case.search_movie.filter;

import entity.movie.Movie;

/**
 * Matches the selected genre without depending on letter case.
 *
 * <ul>
 *   <li>Input: The search controller supplies a selected genre and the interactor supplies
 *       candidates.
 *   <li>Action: Matches the selected genre without depending on letter case.
 *   <li>Output: The search interactor receives a boolean keep/discard decision.
 * </ul>
 *
 * <p>SOLID: OCP adds genre filtering through the existing filter interface.
 *
 * <p>Pattern: Concrete Strategy.
 */
public class GenreFilter implements MovieFilter {

  private final String genre;

  /**
   * Validates and stores this single filter criterion.
   *
   * <ul>
   *   <li>Input: The search controller supplies the selected genre label.
   *   <li>Action: Validates and stores this single filter criterion.
   *   <li>Output: The controller adds this strategy to the search request filter list.
   * </ul>
   *
   * <p>SOLID: OCP adds genre filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param genre nonblank genre label selected by the search controls
   */
  public GenreFilter(String genre) {
    if (genre == null || genre.isBlank()) {
      throw new IllegalArgumentException("Genre cannot be empty");
    }
    this.genre = genre.trim();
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
   * <p>SOLID: OCP adds genre filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @return whether the movie passes this filter strategy
   */
  @Override
  public boolean matches(Movie movie) {
    for (String movieGenre : movie.getGenres()) {
      if (movieGenre.equalsIgnoreCase(genre)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the normalized genre selected by the controller without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the normalized genre selected by the controller.
   *   <li>Action: Returns the normalized genre selected by the controller without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the normalized genre selected by
   *       the controller.
   * </ul>
   *
   * <p>SOLID: OCP adds genre filtering through the existing filter interface.
   *
   * <p>Pattern: Concrete Strategy.
   *
   * @return normalized genre selected by the controller
   */
  public String getGenre() {
    return genre;
  }
}
