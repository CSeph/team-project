package use_case.account.logout;

/**
 * The Logout Interactor.
 */
public class LogoutInteractor implements LogoutInputBoundary {
    /** Gives access to operating user logout.*/
    private final LogoutUserDataAccessInterface userDataAccessObject;

    /** Handles the success and failure result of logging out. */
    private final LogoutOutputBoundary logoutPresenter;

    /**
     * Creates a new logout interactor with the required data access and presentation dependencies.
     *
     * @param userDataAccessInterface The interface for user logout.
     * @param logoutOutputBoundary The interface for presenting logging out results.
     */
    public LogoutInteractor(LogoutUserDataAccessInterface userDataAccessInterface,
                            LogoutOutputBoundary logoutOutputBoundary) {
        this.userDataAccessObject = userDataAccessInterface;
        this.logoutPresenter = logoutOutputBoundary;
    }

    @Override
    public void execute() {
        final String username = userDataAccessObject.getCurrentUsername();

        userDataAccessObject.logout();

        final LogoutOutputData outputData = new LogoutOutputData(username);
        logoutPresenter.prepareSuccessView(outputData);
    }
}