package use_case.account.login;

import entity.account.User;

/** DAO interface for the Login Use Case. */
public interface LoginUserDataAccessInterface {

  /**
   * Checks if the given username exists.
   *
   * @param username the username to look for
   * @return true if a user with the given username exists; false otherwise
   */
  boolean existsByName(String username);

  /**
   * Saves the user.
   *
   * @param user the user to save
   */
  void save(User user);

  /**
   * Returns the user with the given username.
   *
   * @param username the username to look up
   * @return the user with the given username
   */
  User get(String username);

  /**
   * Sets the username associated with the active login session.
   *
   * @param name username to mark as active
   */
  void setCurrentUsername(String name);

  /**
   * Returns the active session username, or null when logged out.
   *
   * @return the active username, or null when logged out
   */
  String getCurrentUsername();
}
