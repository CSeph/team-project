package use_case.mainpage_overview;

/** Reports a profile-storage failure to the profile-overview use case. */
public class ProfileDataAccessException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * Creates a profile-loading failure for the use case to present.
   *
   * @param message explanation supplied by the profile adapter
   */
  public ProfileDataAccessException(String message) {
    super(message);
  }
}
