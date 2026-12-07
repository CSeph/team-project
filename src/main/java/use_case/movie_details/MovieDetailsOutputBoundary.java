package use_case.movie_details;

/** Defines how selected-movie outcomes cross into presentation. */
public interface MovieDetailsOutputBoundary {
  /**
   * Presents the selected movie details.
   *
   * @param output response DTO or output port supplied by the caller
   */
  void prepareSuccessView(MovieDetailsOutputData output);

  /**
   * Presents a movie details failure message.
   *
   * @param message readable application failure message
   */
  void prepareFailView(String message);

  /**
   * Forwards the failure message to the failure view.
   *
   * @param code stable application failure code
   * @param message readable application failure message
   */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
