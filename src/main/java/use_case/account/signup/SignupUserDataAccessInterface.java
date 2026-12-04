
package use_case.account.signup;

/**
 * Data access operations required by the signup use case.
 */
public interface SignupUserDataAccessInterface {

    void signUp(String username, String password);
}