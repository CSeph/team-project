package use_case.account.signup;

import entity.account.User;
import entity.account.UserFactory;

/** The Signup Interactor. */
public class SignupInteractor implements SignupInputBoundary {
  private final SignupUserDataAccessInterface userDataAccessObject;
  private final SignupOutputBoundary userPresenter;
  private final UserFactory userFactory;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param signupDataAccessInterface signup data access interface
   * @param signupOutputBoundary signup output boundary
   * @param userFactory factory used to create account entities
   */
  public SignupInteractor(
      SignupUserDataAccessInterface signupDataAccessInterface,
      SignupOutputBoundary signupOutputBoundary,
      UserFactory userFactory) {
    this.userDataAccessObject = signupDataAccessInterface;
    this.userPresenter = signupOutputBoundary;
    this.userFactory = userFactory;
  }

  @Override
  public void execute(SignupInputData signupInputData) {
    if (userDataAccessObject.existsByName(signupInputData.getUsername())) {
      userPresenter.prepareFailView("User already exists.");
    } else if (!signupInputData.getPassword().equals(signupInputData.getRepeatPassword())) {
      userPresenter.prepareFailView("Passwords don't match.");
    } else if ("".equals(signupInputData.getPassword())) {
      userPresenter.prepareFailView("New password cannot be empty");
    } else if ("".equals(signupInputData.getUsername())) {
      userPresenter.prepareFailView("Username cannot be empty");
    } else {
      final User user =
          userFactory.create(signupInputData.getUsername(), signupInputData.getPassword());
      userDataAccessObject.save(user);

      final SignupOutputData signupOutputData = new SignupOutputData(user.getName());
      userPresenter.prepareSuccessView(signupOutputData);
    }
  }

  @Override
  public void switchToLoginView() {
    userPresenter.switchToLoginView();
  }
}
