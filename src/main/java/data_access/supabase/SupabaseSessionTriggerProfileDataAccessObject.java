package data_access.supabase;

import entity.TriggerCategory;
import entity.TriggerProfile;

import java.util.List;
import java.util.Objects;

import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;

public class SupabaseSessionTriggerProfileDataAccessObject
        implements TriggerProfileDataAccessInterface {

    private final SupabaseAuthDataAccessObject authDataAccessObject;
    private final TriggerProfileDataAccessInterface profileDataAccessObject;

    public SupabaseSessionTriggerProfileDataAccessObject(
            SupabaseAuthDataAccessObject authDataAccessObject,
            TriggerProfileDataAccessInterface profileDataAccessObject) {

        this.authDataAccessObject =
                Objects.requireNonNull(authDataAccessObject);

        this.profileDataAccessObject =
                Objects.requireNonNull(profileDataAccessObject);
    }

    @Override
    public String getCurrentUsername() {
        final SupabaseSession session =
                authDataAccessObject.getCurrentSession();

        return session == null ? null : session.getUsername();
    }

    @Override
    public List<TriggerCategory> getAvailableTriggerCategories() {
        return profileDataAccessObject.getAvailableTriggerCategories();
    }

    @Override
    public TriggerProfile getTriggerProfile(String username) {
        final String currentUsername = getCurrentUsername();

        if (currentUsername == null
                || username == null
                || !currentUsername.equals(username)) {
            throw new IllegalArgumentException(
                    "You must be logged in to access this profile.");
        }

        try {
            return profileDataAccessObject.getTriggerProfile(username);
        }
        catch (IllegalArgumentException exception) {
            // A Supabase user may not have an account in the old CSV file.
            return new TriggerProfile();
        }
    }

    @Override
    public void saveTriggerProfile(
            String username,
            TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {

        profileDataAccessObject.saveTriggerProfile(
                username, triggerProfile);
    }

    @Override
    public void saveAccountSettings(
            String currentUsername,
            String newUsername,
            String newPassword,
            String selectedProfilePicturePath,
            TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {

        profileDataAccessObject.saveAccountSettings(
                currentUsername,
                newUsername,
                newPassword,
                selectedProfilePicturePath,
                triggerProfile);
    }
}