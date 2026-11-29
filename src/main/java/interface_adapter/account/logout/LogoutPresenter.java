package interface_adapter.account.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.account.logged_in.LoggedInState;
import interface_adapter.account.logged_in.LoggedInViewModel;
import interface_adapter.account.login.LoginState;
import interface_adapter.account.login.LoginViewModel;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.logout.LogoutOutputData;
import view.LoginView;

/**
 * The Presenter for the Logout Use Case.
 */
public class LogoutPresenter implements LogoutOutputBoundary {

    private LoggedInViewModel loggedInViewModel;
    private ViewManagerModel viewManagerModel;
    private LoginViewModel loginViewModel;

    private final LoginView loginView;

    public LogoutPresenter(ViewManagerModel viewManagerModel,
                          LoggedInViewModel loggedInViewModel,
                           LoginViewModel loginViewModel, LoginView loginView) {
        this.viewManagerModel = viewManagerModel;
        this.loggedInViewModel = loggedInViewModel;
        this.loginViewModel = loginViewModel;
        this.loginView = loginView;
    }

    @Override
    public void prepareSuccessView(LogoutOutputData response) {
        // We need to switch to the login view, which should have
        // an empty username and password.

        // We also need to set the username in the LoggedInState to
        // the empty string.

        final LoggedInState loggedInState = loggedInViewModel.getState();
        loggedInState.setUsername("");
        loggedInViewModel.setState(loggedInState);
        loggedInViewModel.notifyStateChanged();

        loginView.resetFields();

        // This code tells the View Manager to switch to the LoginView.
        this.viewManagerModel.setState(LoginViewModel.VIEW_NAME);
        this.viewManagerModel.notifyViewChanged();
    }
}