package use_case.account.logout;

/** The Logout Interactor. */
public class LogoutInteractor implements LogoutInputBoundary {
  private LogoutUserDataAccessInterface userDataAccessObject;
  private LogoutOutputBoundary logoutPresenter;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param userDataAccessInterface account persistence boundary
   * @param logoutOutputBoundary logout output boundary
   */
  public LogoutInteractor(
      LogoutUserDataAccessInterface userDataAccessInterface,
      LogoutOutputBoundary logoutOutputBoundary) {
    // TODO: save the DAO and Presenter in the instance variables.
  }

  @Override
  public void execute() {
    // TODO: implement the logic of the Logout Use Case
    // * set the current username to null in the DAO
    // * instantiate the `LogoutOutputData`, which needs to contain the username.
    // * tell the presenter to prepare a success view.
  }
}
