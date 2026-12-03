package interface_adapter.account.settings;

import entity.TriggerCategory;
import entity.TriggerProfile;

import java.util.ArrayList;
import java.util.List;

public class EditTriggerProfileState {
    private List<TriggerCategory> availableCategories = new ArrayList<>();
    private TriggerProfile triggerProfile;

    private String username;
    private String profilePicturePath;
    private String errorMessage;

    public List<TriggerCategory> getAvailableCategories() {
        return new ArrayList<>(availableCategories);
    }

    public void setAvailableCategories(List<TriggerCategory> availableCategories) {
        this.availableCategories = new ArrayList<>(availableCategories);
    }

    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }

    public void setTriggerProfile(TriggerProfile triggerProfile) {
        this.triggerProfile = triggerProfile;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public void setProfilePicturePath(String profilePicturePath) {
        this.profilePicturePath = profilePicturePath;
    }

    public String getErrorMessage() {
        return errorMessage;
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
