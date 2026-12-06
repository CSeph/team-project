package interface_adapter.account.signup;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import use_case.account.signup.SignupField;
import use_case.account.signup.SignupOutputBoundary;
import use_case.account.signup.SignupOutputData;

/** The Presenter for the Signup Use Case. */
public class SignupPresenter implements SignupOutputBoundary {
  private final SignupViewModel signupViewModel;
  private final ViewManagerModel viewManagerModel;

  /**
   * Connects signup results to registration state and application navigation.
   *
   * @param viewManagerModel navigation model used after signup or a request to sign in
   * @param signupViewModel registration state observed by the signup view
   * @param loginViewModel login model accepted by the existing application composition
   */
  public SignupPresenter(
      ViewManagerModel viewManagerModel,
      SignupViewModel signupViewModel,
      LoginViewModel loginViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.signupViewModel = signupViewModel;
  }

  @Override
  public void prepareSuccessView(SignupOutputData response) {
    signupViewModel.requestReset();
    viewManagerModel.setState(ProfileOverviewViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }

  @Override
  public void prepareFailView(String error) {
    prepareFailView(error, SignupField.USERNAME);
  }

  /**
   * Shows the message under the box it belongs to and clears the other two, so an old message never
   * stays next to a box that is now fine.
   *
   * @param error the explanation of the failure
   * @param field the input the failure belongs to
   */
  @Override
  public void prepareFailView(String error, SignupField field) {
    final SignupState signupState = signupViewModel.getState();
    signupState.setUsernameError(field == SignupField.USERNAME ? error : null);
    signupState.setPasswordError(field == SignupField.PASSWORD ? error : null);
    signupState.setRepeatPasswordError(field == SignupField.REPEAT_PASSWORD ? error : null);
    signupViewModel.setState(signupState);
    signupViewModel.notifyStateChanged();
  }

  @Override
  public void switchToLoginView() {
    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }
}
