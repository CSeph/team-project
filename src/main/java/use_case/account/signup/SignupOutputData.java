package use_case.account.signup;

/** Output Data for the Signup Use Case. */
public class SignupOutputData {

  private final String username;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param username account whose profile is requested
   */
  public SignupOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
