package use_case.account.login;

/**
 * The Login Interactor.
 */
public class LoginInteractor implements LoginInputBoundary {
    /** Gives access to operating user login.*/
    private final LoginAuthenticationDataAccessInterface userDataAccessObject;

    /** Handles the success and failure result of logging out. */
    private final LoginOutputBoundary loginPresenter;

    /**
     * Creates a new login interactor with the required data access and presentation dependencies.
     *
     * @param loginUserDataAccessInterface The interface for user login.
     * @param loginOutputBoundary The interface for presenting login results.
     */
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