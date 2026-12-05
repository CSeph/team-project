package use_case.account.change_password;

/**
 * Output Data for the Change Password Use Case.
 */
public class ChangePasswordOutputData {
    /** The user's username. */
    private final String username;

    /**
     * Creates a new change password output data for a successful change in password.
     * @param username The username of the account whose password was changed.
     */
    public ChangePasswordOutputData(String username) {
        this.username = username;
    }

    // Getter
    public String getUsername() {
        return username;
    }
}