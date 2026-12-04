package use_case.account.change_password;

/**
 * DAO interface for the Change Password Use Case.
 */
public interface ChangePasswordUserDataAccessInterface {

    /**
     * Updates the password of the currently authenticated user.
     * @param newPassword the new password
     */
    void changePassword(String newPassword);
}