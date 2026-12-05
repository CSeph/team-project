package use_case.account.login;

/**
 * The Input Data for the Login Use Case.
 */
public class LoginInputData {

    /** The User's username. */
    private final String username;

    /** The User's password. */
    private final String password;

    /**
     * Creates a new login input data with the given User's username and password.
     *
     * @param username The user's username entered.
     * @param password The user's password entered.
     */
    public LoginInputData(String username, String password) {
        this.username = username;
        this.password = password;
    }

    //Getters
    String getUsername() {
        return username;
    }

    String getPassword() {
        return password;
    }

}