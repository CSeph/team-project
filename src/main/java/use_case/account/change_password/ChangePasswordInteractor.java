package use_case.account.change_password;

/**
 * The Change Password Interactor.
 */
public class ChangePasswordInteractor implements ChangePasswordInputBoundary {
    /** Gives access to operating user password change.*/
    private final ChangePasswordUserDataAccessInterface userDataAccessObject;

    /** Handles the success and failure result of changing the password out. */
    private final ChangePasswordOutputBoundary userPresenter;

    /**
     * Creates a new change password interactor  with its required dependencies.
     *
     * @param changePasswordDataAccessInterface The data access interfaced used to change the password.
     * @param changePasswordOutputBoundary The presenter that displays the result of changing password.
     */
    public ChangePasswordInteractor(
            ChangePasswordUserDataAccessInterface changePasswordDataAccessInterface,
            ChangePasswordOutputBoundary changePasswordOutputBoundary) {

        this.userDataAccessObject = changePasswordDataAccessInterface;
        this.userPresenter = changePasswordOutputBoundary;
    }

    @Override
    public void execute(ChangePasswordInputData changePasswordInputData) {

        final String newPassword = changePasswordInputData.getPassword();

        if (newPassword == null || newPassword.isBlank()) {
            userPresenter.prepareFailView("New password cannot be empty.");
            return;
        }

        try {
            userDataAccessObject.changePassword(newPassword);
            final ChangePasswordOutputData outputData =
                    new ChangePasswordOutputData(
                            changePasswordInputData.getUsername());
            userPresenter.prepareSuccessView(outputData);
        } catch (RuntimeException exception) {
            final String message = exception.getMessage() == null
                    ? "Password change failed. Please try again."
                    : exception.getMessage();
            userPresenter.prepareFailView(message);
        }
    }
}