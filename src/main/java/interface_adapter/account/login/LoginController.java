package interface_adapter.account.login;

import use_case.account.login.LoginInputBoundary;
import use_case.account.login.LoginInputData;

/** The controller for the Login Use Case. */
public class LoginController {

  private final LoginInputBoundary loginUseCaseInteractor;

  /**
   * Connects sign-in and navigation actions from the login view to the supplied input boundary.
   *
   * @param loginUseCaseInteractor use case that receives credentials and navigation requests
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

  /** Executes the "switch to SignUpView" Use Case. */
  public void switchToSignupView() {
    loginUseCaseInteractor.switchToSignupView();
  }

  /** Executes the "switch to SearchMoviewView" Use Case. */
  public void switchToSearchMovieView() {
    loginUseCaseInteractor.switchToSearchMovieView();
  }
}
