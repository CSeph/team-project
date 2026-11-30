package use_case.account.edit_trigger_profile;

import entity.TriggerProfile;

public class EditTriggerProfileInputData {
    private final String currentUsername;
    private final String newUsername;
    private final String newPassword;
    private final String selectedProfilePicturePath;
    private final TriggerProfile triggerProfile;

    public EditTriggerProfileInputData(String currentUsername, String newUsername, String newPassword, String selectedProfilePicturePath, TriggerProfile triggerProfile) {
        this.currentUsername = currentUsername;
        this.newUsername = newUsername;
        this.newPassword = newPassword;
        this.selectedProfilePicturePath = selectedProfilePicturePath;
        this.triggerProfile = triggerProfile;
    }

    public String getCurrentUsername() {
        return currentUsername;
    }

    public String getNewUsername() {
        return newUsername;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public String getSelectedProfilePicturePath() {
        return selectedProfilePicturePath;
    }

    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }
}
