package interface_adapter.account.logout;

import use_case.account.logout.LogoutInputBoundary;

/** The controller for the Logout Use Case. */
public class LogoutController {
  private LogoutInputBoundary logoutUseCaseInteractor;

  /**
   * Connects the sign-out action from the profile view to the supplied logout boundary.
   *
   * @param logoutUseCaseInteractor use case that ends the current session and presents logout
   *     completion
   */
  public LogoutController(LogoutInputBoundary logoutUseCaseInteractor) {
    this.logoutUseCaseInteractor = logoutUseCaseInteractor;
  }

  /** Executes the Logout Use Case. */
  public void execute() {
    logoutUseCaseInteractor.execute();
  }
}
