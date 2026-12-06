package interface_adapter.account.signup;

import use_case.account.signup.SignupInputBoundary;
import use_case.account.signup.SignupInputData;

/** Controller for the Signup Use Case. */
public class SignupController {

  private final SignupInputBoundary userSignupUseCaseInteractor;

  /**
   * Connects registration actions from the signup view to the supplied use-case boundary.
   *
   * @param userSignupUseCaseInteractor use case that receives signup input and navigation requests
   */
  public SignupController(SignupInputBoundary userSignupUseCaseInteractor) {
    this.userSignupUseCaseInteractor = userSignupUseCaseInteractor;
  }

  /**
   * Executes the Signup Use Case.
   *
   * @param username the username to sign up
   * @param password1 the password
   * @param password2 the password repeated
   */
  public void execute(String username, String password1, String password2) {
    final SignupInputData signupInputData = new SignupInputData(username, password1, password2);
    userSignupUseCaseInteractor.execute(signupInputData);
  }

  /** Executes the "switch to LoginView" Use Case. */
  public void switchToLoginView() {
    userSignupUseCaseInteractor.switchToLoginView();
  }
}
