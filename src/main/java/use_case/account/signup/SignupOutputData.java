package use_case.account.signup;

/**
 * Output Data for the Signup Use Case.
 */
public class SignupOutputData {
    /** The username of the new user that just registered. */
    private final String username;

    /**
     * Creates a new signup output data for the user that registered.
     *
     * @param username The username of the user that just registered.
     */
    public SignupOutputData(String username) {
        this.username = username;
    }

    // Getter
    public String getUsername() {
        return username;
    }

}