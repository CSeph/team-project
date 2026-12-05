package use_case.account.change_password;

/**
 * The input data for the Change Password Use Case.
 */
public class ChangePasswordInputData {
    /** The new password that the user has inputted. */
    private final String password;

    /** The username of the user who is changing password.*/
    private final String username;

    /**
     * Creates a new input change password data for the changing password use case.
     * @param password The new password.
     * @param username The username of the user who is changing password.
     */
    public ChangePasswordInputData(String password, String username) {
        this.password = password;
        this.username = username;
    }

    //Getters
    String getPassword() {
        return password;
    }

    String getUsername() {
        return username;
    }
}