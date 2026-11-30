package interface_adapter.account.logged_in;

import use_case.account.change_password.ChangePasswordInputBoundary;
import use_case.account.change_password.ChangePasswordInputData;

/** Controller for the Change Password Use Case. */
public class ChangePasswordController {
  private final ChangePasswordInputBoundary userChangePasswordUseCaseInteractor;

  /**
   * Connects UI requests to the application input boundary.
   *
   * @param userChangePasswordUseCaseInteractor user change password use case interactor
   */
  public ChangePasswordController(ChangePasswordInputBoundary userChangePasswordUseCaseInteractor) {
    this.userChangePasswordUseCaseInteractor = userChangePasswordUseCaseInteractor;
  }

  /**
   * Executes the Change Password Use Case.
   *
   * @param password the new password
   * @param username the user whose password to change
   */
  public void execute(String password, String username) {
    final ChangePasswordInputData changePasswordInputData =
        new ChangePasswordInputData(username, password);

    userChangePasswordUseCaseInteractor.execute(changePasswordInputData);
  }
}
