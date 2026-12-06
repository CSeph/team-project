package use_case.analyze;

/** Reports malformed subtitle content to the Analyze use case. */
public class InvalidCaptionFileException extends RuntimeException {

  /**
   * Creates a failure describing invalid subtitle contents.
   *
   * @param message format problem reported by the caption loader
   */
  public InvalidCaptionFileException(String message) {
    super(message);
  }
}
