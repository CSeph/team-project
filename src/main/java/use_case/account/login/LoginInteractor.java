package use_case.account.login;

import entity.account.User;

/** The Login Interactor. */
public class LoginInteractor implements LoginInputBoundary {
  private final LoginUserDataAccessInterface userDataAccessObject;
  private final LoginOutputBoundary loginPresenter;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param userDataAccessInterface account persistence boundary
   * @param loginOutputBoundary login outcome presenter
   */
  public LoginInteractor(
      LoginUserDataAccessInterface userDataAccessInterface,
      LoginOutputBoundary loginOutputBoundary) {
    this.userDataAccessObject = userDataAccessInterface;
    this.loginPresenter = loginOutputBoundary;
  }

  @Override
  public void execute(LoginInputData loginInputData) {
    final String username = loginInputData.getUsername();
    final String password = loginInputData.getPassword();
    if (!userDataAccessObject.existsByName(username)) {
      loginPresenter.prepareFailView(username + ": Account does not exist.");
    } else {
      final String pwd = userDataAccessObject.get(username).getPassword();
      if (!password.equals(pwd)) {
        loginPresenter.prepareFailView("Incorrect password for \"" + username + "\".");
      } else {

        final User user = userDataAccessObject.get(loginInputData.getUsername());

        userDataAccessObject.setCurrentUsername(username);

        final LoginOutputData loginOutputData = new LoginOutputData(user.getName());
        loginPresenter.prepareSuccessView(loginOutputData);
      }
    }
  }
}
