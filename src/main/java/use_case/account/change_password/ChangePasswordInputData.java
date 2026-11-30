package use_case.account.change_password;

/** The input data for the Change Password Use Case. */
public class ChangePasswordInputData {

  private final String password;
  private final String username;

  /**
   * Stores the inputs supplied to this application operation.
   *
   * @param password password supplied by the caller
   * @param username account whose profile is requested
   */
  public ChangePasswordInputData(String password, String username) {
    this.password = password;
    this.username = username;
  }

  String getPassword() {
    return password;
  }

  String getUsername() {
    return username;
  }
}
