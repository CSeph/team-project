package use_case.account.logout;

/**
 * DAO interface for the Logout Use Case.
 */
public interface LogoutUserDataAccessInterface {

    String getCurrentUsername();

    /**
     * Logs out the currently authenticated user.
     */
    void logout();
}