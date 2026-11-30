package entity.account;

/** Factory for creating CommonUser objects. */
public class UserFactory {

  /**
   * Creates an account entity with the supplied username and password.
   *
   * @param name username to mark as active
   * @param password password supplied by the caller
   * @return the newly created user
   */
  public User create(String name, String password) {
    return new User(name, password);
  }
}
