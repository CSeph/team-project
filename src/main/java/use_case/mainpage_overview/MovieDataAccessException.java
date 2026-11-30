package use_case.mainpage_overview;

/** Signals that a movie provider could not complete a retrieval operation. */
public class MovieDataAccessException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  /**
   * Creates an exception describing a failed operation.
   *
   * @param message description of the failure
   */
  public MovieDataAccessException(String message) {
    super(message);
  }

  /** Preserves a transport or parsing cause without exposing response credentials. */
  public MovieDataAccessException(String message, Throwable cause) {
    super(message, cause);
  }
}
