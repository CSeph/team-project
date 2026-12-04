
package entity.account;

/**
 * Factory for creating User objects.
 */
public class UserFactory {

    /**
     * Creates a user for existing local account functionality.
     */
    public User create(String name, String password) {
        return new User(name, password);
    }

    /**
     * Creates a user with a Supabase UUID.
     */
    public User create(String id, String name, String password) {
        return new User(id, name, password);
    }
}