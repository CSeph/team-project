package use_case.account.change_password;

/** Output Data for the Change Password Use Case. */
public class ChangePasswordOutputData {

  private final String username;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param username account whose profile is requested
   */
  public ChangePasswordOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
