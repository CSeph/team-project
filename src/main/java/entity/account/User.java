package entity.account;

import entity.TriggerProfile;

/**
 * Represents a user of the Trigger Warning application.
 */
public class User {
    /** The Supabase UUID of the user.*/
    private String id;

    /** The User's username.*/
    private String name;

    /** The User's password.*/
    private String password;

    /** The file path to the User's profile picture.*/
    private String profilePicturePath;

    /** The User's trigger profile account.*/
    private TriggerProfile accountInfo;

    /** Creates a new user with the given non-empty name and non-empty password.
     *
     * @param name The user's username.
     * @param password The user's password.
     * @throws IllegalArgumentException if the password or username are empty.
     * */
    public User(String name, String password) {
        if ("".equals(name)) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if ("".equals(password)) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        this.name = name;
        this.password = password;
    }

    /** Creates a new user with a given Supabase UUID.
     *
     * @param id This User's saved account id.
     * @param name This User's username.
     * @param password This Use's account password.
     */
    public User(String id, String name, String password) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username is invalid. It cannot be empty.");
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password is invalid. It cannot be empty.");
        }

        this.id = id;
        this.name = name;
        this.password = password;
        this.profilePicturePath = null;
        this.accountInfo = new TriggerProfile();
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public TriggerProfile getAccountInfo() {
        return accountInfo;
    }

    // Setters
    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty.");
        }
        this.name = name;
    }

    public void setPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty.");
        }
        this.password = password;
    }

    public void setProfilePicturePath(String profilePicturePath) {
        this.profilePicturePath = profilePicturePath;
    }

    public void setAccountInfo(TriggerProfile accountInfo) {
        if (accountInfo == null) {
            throw new IllegalArgumentException(
                    "Trigger profile cannot be null.");
        }
        this.accountInfo = accountInfo;
    }
}