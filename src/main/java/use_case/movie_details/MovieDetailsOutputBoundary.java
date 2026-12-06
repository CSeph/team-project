package use_case.movie_details;

/** Defines how selected-movie outcomes cross into presentation. */
public interface MovieDetailsOutputBoundary {
  /**
   * @param output response DTO or output port supplied by the caller
   */
  void prepareSuccessView(MovieDetailsOutputData output);

  /**
   * @param message readable application failure message
   */
  void prepareFailView(String message);

  /**
   * @param code stable application failure code
   * @param message readable application failure message
   */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
