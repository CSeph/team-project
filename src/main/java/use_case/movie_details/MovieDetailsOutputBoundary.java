package use_case.movie_details;

/** Output port implemented by either the panel presenter or the JSON presenter. */
public interface MovieDetailsOutputBoundary {
  /** Receives immutable movie metadata after a successful retrieval. */
  void prepareSuccessView(MovieDetailsOutputData output);

  /** Receives a human-readable failure. */
  void prepareFailView(String message);

  /** Receives a stable code where the consumer needs a machine-readable failure. */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
