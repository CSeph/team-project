package use_case.account.signup;

/**
 * The Input Data for the Signup Use Case.
 */
public class SignupInputData {
    /** The username entered by the user for the new account. */
    private final String username;

    /** The password entered by the user for the new account. */
    private final String password;

    /** The repeated password entered by the user used for confirming password entry. */
    private final String repeatPassword;

    /**
     * Creates a new signup input data with the given account credentials.
     *
     * @param username The username entered by the user.
     * @param password The password entered by the user.
     * @param repeatPassword The password re-entered by the user to confirm password.
     */
    public SignupInputData(String username, String password, String repeatPassword) {
        this.username = username;
        this.password = password;
        this.repeatPassword = repeatPassword;
    }

    // Getters
    String getUsername() {
        return username;
    }

    String getPassword() {
        return password;
    }

    public String getRepeatPassword() {
        return repeatPassword;
    }
}