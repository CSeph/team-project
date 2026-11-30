package use_case.saved_movies;

/**
 * Defines presentation of saved-collection outcomes.
 *
 * <ul>
 *   <li>Input: the saved-movies interactor supplies committed state or a safe failure message.
 *   <li>Action: defines presentation of saved-collection outcomes.
 *   <li>Output: a presentation adapter updates the details and profile view models.
 * </ul>
 *
 * <p>SOLID: DIP lets the use case report results without importing Swing. Pattern: Adapter output
 * port.
 */
public interface SavedMoviesOutputBoundary {

  /**
   * Presents the committed collection and selected membership.
   *
   * <ul>
   *   <li>Input: the interactor supplies a SavedMoviesOutputData snapshot.
   *   <li>Action: presents the committed collection and selected membership.
   *   <li>Output: the presentation adapter updates details and matching profile state.
   * </ul>
   *
   * <p>SOLID: DIP lets the use case report results without importing Swing. Pattern: Adapter output
   * port.
   *
   * @param outputData committed collection outcome supplied by the interactor
   */
  void prepareSuccessView(SavedMoviesOutputData outputData);

  /**
   * Presents an actionable validation or persistence failure.
   *
   * <ul>
   *   <li>Input: the interactor supplies a safe failure explanation.
   *   <li>Action: presents an actionable validation or persistence failure.
   *   <li>Output: the presentation adapter displays the message without claiming success.
   * </ul>
   *
   * <p>SOLID: DIP lets the use case report results without importing Swing. Pattern: Adapter output
   * port.
   *
   * @param errorMessage safe failure explanation supplied by the interactor
   */
  void prepareFailView(String errorMessage);
}
