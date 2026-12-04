package use_case.account.login;

import entity.account.User;

/**
 * Data access operations for existing account storage.
 */
public interface LoginUserDataAccessInterface {
    void authenticate(String username, String password);
    String getCurrentUsername();
    void setCurrentUsername(String username);
    User get(String username);
    /**
     * Checks if the given username exists.
     * @param username the username to look for
     * @return true if a user with the given username exists; false otherwise
     */
    boolean existsByName(String username);

    /**
     * Saves the user.
     * @param user the user to save
     */
    void save(User user);
}