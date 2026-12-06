package interface_adapter.account.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.logged_in.LoggedInState;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.login.LoginViewModel;
import interface_adapter.profile_overview.ProfileOverviewState;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.logout.LogoutOutputData;
import view.LoginView;

/** The Presenter for the Logout Use Case. */
public class LogoutPresenter implements LogoutOutputBoundary {

  private LoggedInViewModel loggedInViewModel;
  private ViewManagerModel viewManagerModel;
  private LoginViewModel loginViewModel;
  private final ProfileOverviewViewModel profileOverviewViewModel;
  private final LoginView loginView;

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
      LoginView loginView,
      ProfileOverviewViewModel profileOverviewViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.loggedInViewModel = loggedInViewModel;
    this.loginViewModel = loginViewModel;
    this.loginView = loginView;
    this.profileOverviewViewModel = profileOverviewViewModel;
  }

  @Override
  public void prepareSuccessView(LogoutOutputData response) {
    final LoggedInState loggedInState = loggedInViewModel.getState();
    loggedInState.setUsername("");
    loggedInViewModel.setState(loggedInState);
    loggedInViewModel.notifyStateChanged();

    loginView.resetFields();

    this.viewManagerModel.setState(LoginViewModel.VIEW_NAME);
    this.viewManagerModel.notifyViewChanged();

    final ProfileOverviewState profileState = profileOverviewViewModel.getState();
    profileState.reset();
    profileOverviewViewModel.setState(profileState);
    profileOverviewViewModel.notifyStateChanged();
  }
}
