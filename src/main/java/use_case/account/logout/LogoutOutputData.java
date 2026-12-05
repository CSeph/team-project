package use_case.account.logout;

/**
 * Output Data for the Logout Use Case.
 */
public class LogoutOutputData {
    /** The username of the user that is logging out. */
    private final String username;

    /**
     * Creates a new logout output data for the user that is logging out.
     * @param username The logged-out user's username.
     */
    public LogoutOutputData(String username) {
        this.username = username;
    }

    // Getter
    public String getUsername() {
        return username;
    }
}