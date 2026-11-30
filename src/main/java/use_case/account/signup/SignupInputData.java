package use_case.account.signup;

/** The Input Data for the Signup Use Case. */
public class SignupInputData {

  private final String username;
  private final String password;
  private final String repeatPassword;

  /**
   * Stores the inputs supplied to this application operation.
   *
   * @param username account whose profile is requested
   * @param password password supplied by the caller
   * @param repeatPassword repeat password
   */
  public SignupInputData(String username, String password, String repeatPassword) {
    this.username = username;
    this.password = password;
    this.repeatPassword = repeatPassword;
  }

  String getUsername() {
    return username;
  }

  String getPassword() {
    return password;
  }

  public String getRepeatPassword() {
    return repeatPassword;
  }
}
