package use_case.account.login;

/**
 * Output Data for the Login Use Case.
 */
public class LoginOutputData {
    /** The username of the user that is logging in. */
    private final String username;

    /**
     * Creates a new login output data for the user that is logging in.
     * @param username The logging in user's username.
     */
    public LoginOutputData(String username) {
        this.username = username;
    }

    // Getter
    public String getUsername() {
        return username;
    }
}