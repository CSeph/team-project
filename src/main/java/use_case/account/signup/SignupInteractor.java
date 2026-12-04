package use_case.account.signup;

public class SignupInteractor implements SignupInputBoundary {
    private final SignupUserDataAccessInterface userDataAccessObject;
    private final SignupOutputBoundary userPresenter;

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