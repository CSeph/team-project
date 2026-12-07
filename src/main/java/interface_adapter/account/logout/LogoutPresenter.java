package interface_adapter.account.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.logged_in.LoggedInState;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.profile_overview.ProfileOverviewState;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.logout.LogoutOutputData;

/** The Presenter for the Logout Use Case. */
public class LogoutPresenter implements LogoutOutputBoundary {

  private LoggedInViewModel loggedInViewModel;
  private ViewManagerModel viewManagerModel;
  private LoginViewModel loginViewModel;
  private final ProfileOverviewViewModel profileOverviewViewModel;

  /**
   * Connects logout completion to account/profile resets and navigation back to the login view.
   *
   * @param viewManagerModel navigation model that selects the login view
   * @param loggedInViewModel signed-in account state cleared after logout
   * @param loginViewModel login model retained by the existing application composition
   * @param loginView login form whose previous input fields are cleared
   * @param profileOverviewViewModel profile state cleared before another account is displayed
   */
  public LogoutPresenter(
      ViewManagerModel viewManagerModel,
      LoggedInViewModel loggedInViewModel,
      LoginViewModel loginViewModel,
      ProfileOverviewViewModel profileOverviewViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.loggedInViewModel = loggedInViewModel;
    this.loginViewModel = loginViewModel;
    this.profileOverviewViewModel = profileOverviewViewModel;
  }

  @Override
  public void prepareSuccessView(LogoutOutputData response) {

    // Clear the logged-in account state.
    final LoggedInState loggedInState = loggedInViewModel.getState();
    loggedInState.setUsername("");
    loggedInState.setPassword("");
    loggedInState.setPasswordError(null);

    loggedInViewModel.setState(loggedInState);
    loggedInViewModel.notifyStateChanged();

    // Request the login view to clear its input fields.
    loginViewModel.requestReset();

    // Navigate back to the login screen.
    viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();

    // Clear the previous user's profile information.
    final ProfileOverviewState profileState = profileOverviewViewModel.getState();
    profileState.reset();

    profileOverviewViewModel.setState(profileState);
    profileOverviewViewModel.notifyStateChanged();
  }
}
