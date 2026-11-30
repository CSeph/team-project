package use_case.mainpage_overview;

/** Signals that the profile data provider could not complete a request. */
public class ProfileDataAccessException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates an exception describing a failed operation.
   *
   * @param message description of the failure
   */
  public ProfileDataAccessException(String message) {
    super(message);
  }
}
