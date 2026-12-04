package use_case.account.login;

/**
 * Authentication operations required by the login use case.
 */
public interface LoginAuthenticationDataAccessInterface {
    void authenticate(String username, String password);
}