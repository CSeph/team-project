package use_case.account.edit_trigger_profile;

import entity.TriggerCategory;
import entity.TriggerProfile;

import java.util.List;

/**
 * DAO interface for the Editing Trigger Profile Use Case.
 */
public interface TriggerProfileDataAccessInterface {
    /**
     * Retrieves the username of the currently authenticated user.
     *
     * @return the current user's username
     */
    String getCurrentUsername();

    /**
     * Retrieves the trigger categories available to users.
     *
     * @return a list of available trigger categories
     */
    List<TriggerCategory> getAvailableTriggerCategories();

    /**
     * Retrieves the trigger profile associated with a username.
     *
     * @param username the username of the user whose profile is requested
     * @return the user's trigger profile
     */
    TriggerProfile getTriggerProfile(String username);

    /**
     * Saves the updated version of a user's trigger profile.
     * @param username The username of the user that is updating and saving profile.
     * @param triggerProfile The trigger profile to save.
     * @throws TriggerProfileDataAccessException if the profile cannot be saved.
     */
    void saveTriggerProfile(String username, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException;

    /**
     * Saves any changes to the user's full profile account.
     *
     * @param currentUsername The user's existing username.
     * @param newUsername The new username of the user.
     * @param newPassword The new password of the user.
     * @param selectedProfilePicturePath The user's file path to selected profile picture.
     * @param triggerProfile The updated trigger profile saved.
     * @throws TriggerProfileDataAccessException if the account settings cannot be saved.
     */
    void saveAccountSettings(String currentUsername, String newUsername, String newPassword, String selectedProfilePicturePath, TriggerProfile triggerProfile) throws TriggerProfileDataAccessException;
}
