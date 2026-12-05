package use_case.account.signup;

/**
 * The output boundary for the Signup Use Case.
 */
public interface SignupOutputBoundary {

    /**
     * Prepares the success view for the Signup Use Case.
     * @param outputData the output data
     */
    void prepareSuccessView(SignupOutputData outputData);

    /**
     * Prepares the failure view for the Signup Use Case.
     * @param errorMessage the explanation of the failure
     */
    void prepareFailView(String errorMessage);

    /**
     * Prepares the failure view and says which input the failure belongs to.
     *
     * <p>This is a default method so existing implementations keep compiling (OCP): they still
     * receive the message through {@link #prepareFailView(String)}. A presenter that can show
     * the message next to the right box overrides this.</p>
     *
     * @param errorMessage the explanation of the failure
     * @param field the input the failure belongs to
     */
    default void prepareFailView(String errorMessage, SignupField field) {
        prepareFailView(errorMessage);
    }

    /**
     * Switches to the Login View.
     */
    void switchToLoginView();
}