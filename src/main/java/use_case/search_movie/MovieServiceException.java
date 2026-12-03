package use_case.search_movie;

import use_case.mainpage_overview.MovieDataAccessException;

/**
 * Marks a provider failure whose explanation is safe to present to a user.
 *
 * <ul>
 *   <li>Input: a controlled explanation authored by a movie-provider adapter.
 *   <li>Action: distinguishes actionable service errors from arbitrary provider exceptions.
 *   <li>Output: the search presenter may display this explanation; other failures stay generic.
 * </ul>
 *
 * <p>SOLID: SRP confines this type to the public-error contract. Pattern role: Adapter failure
 * translation across the application data-access boundary.
 */
public final class MovieServiceException extends MovieDataAccessException {
  private static final long serialVersionUID = 1L;

  /**
   * Carries a controlled explanation from the movie adapter to the use-case presenter.
   *
   * <ul>
   *   <li>Input: an adapter-authored explanation without credentials or raw response content.
   *   <li>Action: stores the explanation as an application retrieval failure.
   *   <li>Output: the presenter receives an actionable service error.
   * </ul>
   *
   * <p>SOLID: DIP expresses the contract in the application layer. Pattern role: Adapter boundary.
   *
   * @param message public service explanation
   */
  public MovieServiceException(String message) {
    super(message);
  }

  /**
   * Retains a diagnostic cause separately from the public explanation.
   *
   * <ul>
   *   <li>Input: a controlled explanation and transport/parsing cause from the adapter.
   *   <li>Action: retains diagnostics without including the cause in the user-facing message.
   *   <li>Output: the presenter sees the explanation; debugging can inspect the cause.
   * </ul>
   *
   * <p>SOLID: SRP separates the error contract from presentation. Pattern role: Adapter boundary.
   *
   * @param message public service explanation
   * @param cause transport or parsing diagnostic
   */
  public MovieServiceException(String message, Throwable cause) {
    super(message, cause);
  }
}
