package use_case.account.signup;

/**
 * The Signup Interactor.
 */
public class SignupInteractor implements SignupInputBoundary {
    /** Gives access to operating user registration.*/
    private final SignupUserDataAccessInterface userDataAccessObject;

    /** Handles the success and failure of signning up.*/
    private final SignupOutputBoundary userPresenter;

    /**
     * Creates a new signup interactor with the required data access and presentation dependencies.
     *
     * @param signupDataAccessInterface The interface for user registration.
     * @param signupOutputBoundary The interface for presenting signup results.
     */
    public SignupInteractor(
            SignupUserDataAccessInterface signupDataAccessInterface,
            SignupOutputBoundary signupOutputBoundary) {

        this.userDataAccessObject = signupDataAccessInterface;
        this.userPresenter = signupOutputBoundary;
    }

    @Override
    public void execute(SignupInputData signupInputData) {

        final String username = signupInputData.getUsername();
        final String password = signupInputData.getPassword();

        if (username == null || username.trim().isEmpty()) {
            userPresenter.prepareFailView("Username cannot be empty.");
        }
        else if (password == null || password.isEmpty()) {
            userPresenter.prepareFailView("New password cannot be empty.");
        }
        else if (!password.equals(signupInputData.getRepeatPassword())) {
            userPresenter.prepareFailView("Passwords don't match.");
        }
        else {
            try {
                userDataAccessObject.signUp(username.trim(), password);
                final SignupOutputData outputData =
                        new SignupOutputData(username.trim());

                userPresenter.prepareSuccessView(outputData);
            }
            catch (RuntimeException exception) {
                userPresenter.prepareFailView(exception.getMessage());
            }
        }
    }

    @Override
    public void switchToLoginView() {
        userPresenter.switchToLoginView();
    }
}