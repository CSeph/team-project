package use_case.analyze;

/** Signals that a subtitle file cannot be interpreted as valid caption data. */
public class InvalidCaptionFileException extends RuntimeException {

  /**
   * Creates an exception describing a failed operation.
   *
   * @param message description of the failure
   */
  public InvalidCaptionFileException(String message) {
    super(message);
  }
}
