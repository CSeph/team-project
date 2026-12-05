package use_case.account.login;

/**
 * Input Boundary for actions which are related to logging in.
 */
public interface LoginInputBoundary {
    /**
     * Executes the login use case.
     * @param loginInputData the input data.
     */
    void execute(LoginInputData loginInputData);

    /**
     * Executes the switch to signup view use case.
     */
    void switchToSignupView();

    /**
     * Executes the switch to search movie view use case.
     */
    void switchToSearchMovieView();
}