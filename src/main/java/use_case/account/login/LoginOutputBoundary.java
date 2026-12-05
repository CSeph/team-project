package use_case.account.login;

/**
 * The output boundary for the Login Use Case.
 */
public interface LoginOutputBoundary {
    /**
     * Prepares the success view for the Login Use Case.
     * @param outputData the output data.
     */
    void prepareSuccessView(LoginOutputData outputData);

    /**
     * Prepares the failure view for the Login Use Case.
     * @param errorMessage the explanation of the failure.
     */
    void prepareFailView(String errorMessage);

    /**
     * Executes the switch to signup view use case.
     */
    void switchToSignupView();

    /**
     * Executes the switch to search movie view use case.
     */
    void switchToSearchMovieView();
}