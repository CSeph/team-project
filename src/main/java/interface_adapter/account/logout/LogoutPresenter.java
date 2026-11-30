package interface_adapter.account.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.login.LoginViewModel;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.logout.LogoutOutputData;

/** The Presenter for the Logout Use Case. */
public class LogoutPresenter implements LogoutOutputBoundary {

  private LoggedInViewModel loggedInViewModel;
  private ViewManagerModel viewManagerModel;
  private LoginViewModel loginViewModel;

  /**
   * Connects application outcomes to their display destination.
   *
   * @param viewManagerModel model that stores the active view name
   * @param loggedInViewModel display state for the logged-in user
   * @param loginViewModel login display state
   */
  public LogoutPresenter(
      ViewManagerModel viewManagerModel,
      LoggedInViewModel loggedInViewModel,
      LoginViewModel loginViewModel) {
    // TODO: assign to the three instance variables.
  }

  @Override
  public void prepareSuccessView(LogoutOutputData response) {
    // We need to switch to the login view, which should have
    // an empty username and password.

    // We also need to set the username in the LoggedInState to
    // the empty string.

    // TODO: have prepareSuccessView update the LoggedInState
    // 1. get the LoggedInState out of the appropriate View Model,
    // 2. set the username in the state to the empty string
    // 3. notify so that the View that is listening is updated.

    // TODO: have prepareSuccessView update the LoginState
    // 1. get the LoginState out of the appropriate View Model,
    // 2. set the username in the state to be the username of the user that just logged out,
    // 3. notify so that the View that is listening is updated.

    // This code tells the View Manager to switch to the LoginView.
    this.viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    this.viewManagerModel.notifyViewChanged();
  }
}
