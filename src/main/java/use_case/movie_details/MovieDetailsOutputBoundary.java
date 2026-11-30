package use_case.movie_details;

/**
 * Defines how selected-movie outcomes cross into presentation.
 *
 * <ul>
 *   <li>Input: The details interactor supplies an immutable response DTO or a failure.
 *   <li>Action: Defines how selected-movie outcomes cross into presentation.
 *   <li>Output: The metadata presenter updates its view model, or the JSON adapter captures native
 *       data.
 * </ul>
 *
 * <p>SOLID: DIP keeps the details use case independent of Swing and JSON.
 *
 * <p>Pattern: Output port in the Adapter structure.
 */
public interface MovieDetailsOutputBoundary {
  /**
   * Accepts the application outcome for presentation without changing business rules.
   *
   * <ul>
   *   <li>Input: The corresponding search/details interactor supplies a successful response DTO.
   *   <li>Action: Accepts the application outcome for presentation without changing business rules.
   *   <li>Output: The implementing presenter updates a view model or captures native JSON.
   * </ul>
   *
   * <p>SOLID: DIP keeps the details use case independent of Swing and JSON.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param output response DTO or output port supplied by the caller
   */
  void prepareSuccessView(MovieDetailsOutputData output);

  /**
   * Accepts a failure for presentation using the existing output contract.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a human-readable failure message.
   *   <li>Action: Accepts a failure for presentation using the existing output contract.
   *   <li>Output: The implementing presenter updates an error state or records a backend failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps the details use case independent of Swing and JSON.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param message readable application failure message
   */
  void prepareFailView(String message);

  /**
   * Defaults to the existing message callback while allowing JSON adapters to retain the code.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a stable error code and readable message.
   *   <li>Action: Defaults to the existing message callback while allowing JSON adapters to retain
   *       the code.
   *   <li>Output: Existing presenters receive the message; overriding adapters can also classify
   *       the failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps the details use case independent of Swing and JSON.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param code stable application failure code
   * @param message readable application failure message
   */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
