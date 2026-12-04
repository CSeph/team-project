package use_case.account.login;

/**
 * The Login Interactor.
 */
public class LoginInteractor implements LoginInputBoundary {

    private final LoginAuthenticationDataAccessInterface userDataAccessObject;
    private final LoginOutputBoundary loginPresenter;

    public LoginInteractor(
            LoginAuthenticationDataAccessInterface loginUserDataAccessInterface,
            LoginOutputBoundary loginOutputBoundary) {

        this.userDataAccessObject = loginUserDataAccessInterface;
        this.loginPresenter = loginOutputBoundary;
    }

    @Override
    public void execute(LoginInputData loginInputData) {

        final String username = loginInputData.getUsername();
        final String password = loginInputData.getPassword();

        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {

            loginPresenter.prepareFailView(
                    "Username and password cannot be empty.");
            return;
        }

        try {
            userDataAccessObject.authenticate(username.trim(), password);

            final LoginOutputData loginOutputData =
                    new LoginOutputData(username.trim());

            loginPresenter.prepareSuccessView(loginOutputData);
        }
        catch (RuntimeException exception) {
            loginPresenter.prepareFailView(exception.getMessage());
        }
    }

    @Override
    public void switchToSignupView() {
        loginPresenter.switchToSignupView();
    }

    @Override
    public void switchToSearchMovieView() {
        loginPresenter.switchToSearchMovieView();
    }
}