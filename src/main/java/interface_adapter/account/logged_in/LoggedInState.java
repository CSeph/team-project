package interface_adapter.account.logged_in;

/** The State information representing the logged-in user. */
public class LoggedInState {
  private String username = "";

  private String password = "";
  private String passwordError;

  /**
   * Copies the supplied display state.
   *
   * @param copy existing state to copy
   */
  public LoggedInState(LoggedInState copy) {
    username = copy.username;
    password = copy.password;
    passwordError = copy.passwordError;
  }

  // Because of the previous copy constructor, the default constructor must be explicit.
  /** Creates empty display state. */
  public LoggedInState() {}

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getPassword() {
    return password;
  }

  public void setPasswordError(String passwordError) {
    this.passwordError = passwordError;
  }

  public String getPasswordError() {
    return passwordError;
  }
}
