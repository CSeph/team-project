package use_case.mainpage_overview;

/**
 * Signals that a movie provider could not complete a retrieval operation.
 *
 * <ul>
 *   <li>Input: a failure explanation from a movie data-access implementation.
 *   <li>Action: carries a retrieval failure across the existing application port.
 *   <li>Output: use cases translate generic failures to their existing safe failure message.
 * </ul>
 *
 * <p>SOLID: DIP keeps provider failures independent of transport classes. Pattern role: Adapter
 * boundary exception.
 */
public class MovieDataAccessException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /**
   * Creates an exception describing a failed operation.
   *
   * <ul>
   *   <li>Input: the explanation supplied by a movie provider.
   *   <li>Action: retains the diagnostic as an application retrieval failure.
   *   <li>Output: the use-case failure path receives this exception.
   * </ul>
   *
   * <p>SOLID: SRP limits this type to failure transport. Pattern role: Adapter boundary.
   *
   * @param message description of the failure
   */
  public MovieDataAccessException(String message) {
    super(message);
  }

  /**
   * Preserves a transport or parsing cause separately from presentation.
   *
   * <ul>
   *   <li>Input: an adapter explanation and its underlying diagnostic cause.
   *   <li>Action: retains the cause for debugging without formatting UI output.
   *   <li>Output: a movie use case handles the application failure.
   * </ul>
   *
   * <p>SOLID: SRP leaves display decisions to the use case. Pattern role: Adapter boundary.
   *
   * @param message diagnostic explanation
   * @param cause underlying transport or parsing failure
   */
  public MovieDataAccessException(String message, Throwable cause) {
    super(message, cause);
  }
}
