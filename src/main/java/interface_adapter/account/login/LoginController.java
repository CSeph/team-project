package interface_adapter.account.login;

import use_case.account.login.LoginInputBoundary;
import use_case.account.login.LoginInputData;

/** The controller for the Login Use Case. */
public class LoginController {

  private final LoginInputBoundary loginUseCaseInteractor;

  /**
   * Connects UI requests to the application input boundary.
   *
   * @param loginUseCaseInteractor login use case interactor
   */
  public LoginController(LoginInputBoundary loginUseCaseInteractor) {
    this.loginUseCaseInteractor = loginUseCaseInteractor;
  }

  /**
   * Executes the Login Use Case.
   *
   * @param username the username of the user logging in
   * @param password the password of the user logging in
   */
  public void execute(String username, String password) {
    final LoginInputData loginInputData = new LoginInputData(username, password);

    loginUseCaseInteractor.execute(loginInputData);
  }
}
