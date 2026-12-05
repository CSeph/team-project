package use_case.account.login;

/**
 * Authentication operations required by the login use case.
 */
public interface LoginAuthenticationDataAccessInterface {
    /**
     * Authenticates a user's login credentials.
     *
     * @param username The username entered by the user.
     * @param password The password entered by the user.
     */
    void authenticate(String username, String password);
}