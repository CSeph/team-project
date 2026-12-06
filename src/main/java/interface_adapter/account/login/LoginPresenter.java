package interface_adapter.account.login;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.logged_in.LoggedInState;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.signup.SignupViewModel;
import interface_adapter.search_movie.SearchMovieViewModel;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.login.LoginOutputData;

/** The Presenter for the Login Use Case. */
public class LoginPresenter implements LoginOutputBoundary {
  private final LoginViewModel loginViewModel;
  private final LoggedInViewModel loggedInViewModel;
  private final ViewManagerModel viewManagerModel;

  /**
   * Connects authentication results to login/account state and application navigation.
   *
   * @param viewManagerModel navigation model that selects search or signup views
   * @param loggedInViewModel account state populated after a successful login
   * @param loginViewModel sign-in state that receives validation failures and reset requests
   */
  public LoginPresenter(
      ViewManagerModel viewManagerModel,
      LoggedInViewModel loggedInViewModel,
      LoginViewModel loginViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.loggedInViewModel = loggedInViewModel;
    this.loginViewModel = loginViewModel;
  }

  @Override
  public void prepareSuccessView(LoginOutputData response) {
    // Update the logged-in user's state.
    final LoggedInState loggedInState = loggedInViewModel.getState();
    loggedInState.setUsername(response.getUsername());
    this.loggedInViewModel.notifyStateChanged();

    // Clear the LoginViewModel's state.
    this.loginViewModel.setState(new LoginState());
    this.loginViewModel.notifyStateChanged();

    // Navigate to Search Movie.
    this.viewManagerModel.setState(SearchMovieViewModel.VIEW_NAME);
    this.viewManagerModel.notifyViewChanged();
  }

  @Override
  public void prepareFailView(String error) {
    final LoginState loginState = loginViewModel.getState();
    loginState.setLoginError(error);
    loginViewModel.notifyStateChanged();
  }

  @Override
  public void switchToSignupView() {
    viewManagerModel.setState(SignupViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }

  @Override
  public void switchToSearchMovieView() {
    viewManagerModel.setState(SearchMovieViewModel.VIEW_NAME);
    viewManagerModel.notifyViewChanged();
  }
}
