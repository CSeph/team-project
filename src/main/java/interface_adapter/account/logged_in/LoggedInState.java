package interface_adapter.account.logged_in;

/** The State information representing the logged-in user. */
public class LoggedInState {
  private String username = "";
  private String password = "";
  private String passwordError;

  /**
   * Copies existing account presentation values for use by the signed-in view.
   *
   * @param copy presentation state whose username, password field, and error are copied
   */
  public LoggedInState(LoggedInState copy) {
    username = copy.username;
    password = copy.password;
    passwordError = copy.passwordError;
  }

  // Because of the previous copy constructor, the default constructor must be explicit.
  /** Initializes empty signed-in account presentation values for the view model. */
  public LoggedInState() {}

  // Getters
  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }

  public String getPasswordError() {
    return passwordError;
  }

  // Setters
  public void setUsername(String username) {
    this.username = username;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public void setPasswordError(String passwordError) {
    this.passwordError = passwordError;
  }
}
