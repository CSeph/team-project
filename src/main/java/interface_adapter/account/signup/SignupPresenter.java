package interface_adapter.account.signup;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.login.LoginState;
import interface_adapter.account.login.LoginViewModel;
import use_case.account.signup.SignupOutputBoundary;
import use_case.account.signup.SignupOutputData;

/** The Presenter for the Signup Use Case. */
public class SignupPresenter implements SignupOutputBoundary {

  private final SignupViewModel signupViewModel;
  private final LoginViewModel loginViewModel;
  private final ViewManagerModel viewManagerModel;

  /**
   * Connects application outcomes to their display destination.
   *
   * @param viewManagerModel model that stores the active view name
   * @param signupViewModel signup display state
   * @param loginViewModel login display state
   */
  public SignupPresenter(
      ViewManagerModel viewManagerModel,
      SignupViewModel signupViewModel,
      LoginViewModel loginViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.signupViewModel = signupViewModel;
    this.loginViewModel = loginViewModel;
  }

  @Override
  public void prepareSuccessView(SignupOutputData response) {
    // On success, switch to the login view.
    final LoginState loginState = loginViewModel.getState();
    loginState.setUsername(response.getUsername());
    loginViewModel.notifyStateChanged();

    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }

  @Override
  public void prepareFailView(String error) {
    final SignupState signupState = signupViewModel.getState();
    signupState.setUsernameError(error);
    signupViewModel.notifyStateChanged();
  }

  @Override
  public void switchToLoginView() {
    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }
}
