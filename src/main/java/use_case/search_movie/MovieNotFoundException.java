package use_case.search_movie;

import use_case.mainpage_overview.MovieDataAccessException;

/**
 * Identifies absence with the established movienotfound error message.
 *
 * <ul>
 *   <li>Input: A movie provider or JSON response adapter detects a valid missing-movie result.
 *   <li>Action: Identifies absence with the established movienotfound error message.
 *   <li>Output: Search/details interactors or backend callers distinguish absence from a service
 *       failure.
 * </ul>
 *
 * <p>SOLID: LSP preserves the existing movie-data-access exception contract.
 *
 * <p>Pattern: Typed failure in the Adapter structure; no standalone GoF pattern.
 */
public final class MovieNotFoundException extends MovieDataAccessException {
  private static final long serialVersionUID = 1L;

  /**
   * Initializes the established movienotfound message.
   *
   * <ul>
   *   <li>Input: A provider or JSON adapter reports that the requested movie is absent.
   *   <li>Action: Initializes the established movienotfound message.
   *   <li>Output: The calling use case or backend consumer receives a typed data-access failure.
   * </ul>
   *
   * <p>SOLID: LSP preserves the existing movie-data-access exception contract.
   *
   * <p>Pattern: Typed failure in the Adapter structure; no standalone GoF pattern.
   */
  public MovieNotFoundException() {
    super("movienotfound");
  }
}
