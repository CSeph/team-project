package entity.account;

import entity.TriggerProfile;

public class User {
    private String id;
    private String name;
    private String password;
    private String profilePicturePath;
    private TriggerProfile accountInfo;

    /** Creates a user for existing local account functionality.*/
    public User(String name, String password) {
        this(null, name, password);
    }

    /** Creates a user with a Supabase UUID.*/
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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty.");
        }
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty.");
        }
        this.password = password;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public void setProfilePicturePath(String profilePicturePath) {
        this.profilePicturePath = profilePicturePath;
    }

    public TriggerProfile getAccountInfo() {
        return accountInfo;
    }

    public void setAccountInfo(TriggerProfile accountInfo) {
        if (accountInfo == null) {
            throw new IllegalArgumentException(
                    "Trigger profile cannot be null.");
        }
        this.accountInfo = accountInfo;
    }
}