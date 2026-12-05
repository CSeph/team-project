
package use_case.account.signup;

/**
 * Data access operations required by the signup use case.
 */
public interface SignupUserDataAccessInterface {
    /**
     * Registers a new user account.
     * @param username The username for the new account.
     * @param password The password for the new account.
     */
    void signUp(String username, String password);
}