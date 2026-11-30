package use_case.account.login;

/** Output Data for the Login Use Case. */
public class LoginOutputData {

  private final String username;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param username account whose profile is requested
   */
  public LoginOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
