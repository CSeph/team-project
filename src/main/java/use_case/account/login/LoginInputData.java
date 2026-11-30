package use_case.account.login;

/** The Input Data for the Login Use Case. */
public class LoginInputData {

  private final String username;
  private final String password;

  /**
   * Stores the inputs supplied to this application operation.
   *
   * @param username account whose profile is requested
   * @param password password supplied by the caller
   */
  public LoginInputData(String username, String password) {
    this.username = username;
    this.password = password;
  }

  String getUsername() {
    return username;
  }

  String getPassword() {
    return password;
  }
}
