package interface_adapter.account.settings;

import entity.TriggerCategory;
import entity.TriggerProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * The state for the EditTriggerProfile View Model.
 */
public class EditTriggerProfileState {
    private List<TriggerCategory> availableCategories = new ArrayList<>();
    private TriggerProfile triggerProfile;

    private String username;
    private String profilePicturePath;
    private String errorMessage;

    public List<TriggerCategory> getAvailableCategories() {
        return new ArrayList<>(availableCategories);
    }

    // Getters
    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }

    public String getUsername() {
        return username;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    // Setters
    public void setAvailableCategories(List<TriggerCategory> availableCategories) {
        this.availableCategories = new ArrayList<>(availableCategories);
    }

    public void setTriggerProfile(TriggerProfile triggerProfile) {
        this.triggerProfile = triggerProfile;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setProfilePicturePath(String profilePicturePath) {
        this.profilePicturePath = profilePicturePath;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public void reset() {
        availableCategories = new ArrayList<>();
        triggerProfile = null;
        username = null;
        profilePicturePath = null;
        errorMessage = null;
    }
}
