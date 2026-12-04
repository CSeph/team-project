package entity.account;

/**
 * Factory for creating User objects.
 */
public class UserFactory {
    /**
     * Construct a new user using the Trigger App with a given username and password.
     *
     * @param name This User's username.
     * @param password This Use's account password.
     */
    public User create(String name, String password) {
        return new User(name, password);
    }

    /**
     * Construct a new user with Supabase ID.
     *
     * @param id This User's saved account id.
     * @param name This User's username.
     * @param password This Use's account password.
     */
    public User create(String id, String name, String password) {
        return new User(id, name, password);
    }
}