package use_case.account.edit_trigger_profile;

import entity.TriggerCategory;
import entity.TriggerProfile;

import java.util.List;

public interface TriggerProfileDataAccessInterface {
    String getCurrentUsername();
    List<TriggerCategory> getAvailableTriggerCategories();
    TriggerProfile getTriggerProfile(String username);

    void saveTriggerProfile(String username, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException;
    void saveAccountSettings(String currentUsername, String newUsername, String newPassword, String selectedProfilePicturePath, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException;
}
