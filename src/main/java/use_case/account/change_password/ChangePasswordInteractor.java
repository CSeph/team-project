package use_case.account.change_password;

import entity.account.User;
import entity.account.UserFactory;

/** The Change Password Interactor. */
public class ChangePasswordInteractor implements ChangePasswordInputBoundary {
  private final ChangePasswordUserDataAccessInterface userDataAccessObject;
  private final ChangePasswordOutputBoundary userPresenter;
  private final UserFactory userFactory;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param changePasswordDataAccessInterface change password data access interface
   * @param changePasswordOutputBoundary change password output boundary
   * @param userFactory factory used to create account entities
   */
  public ChangePasswordInteractor(
      ChangePasswordUserDataAccessInterface changePasswordDataAccessInterface,
      ChangePasswordOutputBoundary changePasswordOutputBoundary,
      UserFactory userFactory) {
    this.userDataAccessObject = changePasswordDataAccessInterface;
    this.userPresenter = changePasswordOutputBoundary;
    this.userFactory = userFactory;
  }

  @Override
  public void execute(ChangePasswordInputData changePasswordInputData) {
    if ("".equals(changePasswordInputData.getPassword())) {
      userPresenter.prepareFailView("New password cannot be empty");
    } else {
      final User user =
          userFactory.create(
              changePasswordInputData.getUsername(), changePasswordInputData.getPassword());

      userDataAccessObject.changePassword(user);

      final ChangePasswordOutputData changePasswordOutputData =
          new ChangePasswordOutputData(user.getName());
      userPresenter.prepareSuccessView(changePasswordOutputData);
    }
  }
}
