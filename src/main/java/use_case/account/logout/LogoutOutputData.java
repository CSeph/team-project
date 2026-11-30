package use_case.account.logout;

/** Output Data for the Logout Use Case. */
public class LogoutOutputData {

  private final String username;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param username account whose profile is requested
   */
  public LogoutOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
