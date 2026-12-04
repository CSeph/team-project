package use_case.account.change_password;

/**
 * The Change Password Interactor.
 */
public class ChangePasswordInteractor implements ChangePasswordInputBoundary {
    private final ChangePasswordUserDataAccessInterface userDataAccessObject;
    private final ChangePasswordOutputBoundary userPresenter;

    public ChangePasswordInteractor(
            ChangePasswordUserDataAccessInterface changePasswordDataAccessInterface,
            ChangePasswordOutputBoundary changePasswordOutputBoundary) {
        this.userDataAccessObject = changePasswordDataAccessInterface;
        this.userPresenter = changePasswordOutputBoundary;
    }

    @Override
    public void execute(ChangePasswordInputData changePasswordInputData) {
        final String newPassword = changePasswordInputData.getPassword();

        if (newPassword == null || newPassword.isEmpty()) {
            userPresenter.prepareFailView("New password cannot be empty");
        }
        else {
            userDataAccessObject.changePassword(newPassword);

            final ChangePasswordOutputData outputData =
                    new ChangePasswordOutputData(changePasswordInputData.getUsername());

            userPresenter.prepareSuccessView(outputData);
        }
    }
}