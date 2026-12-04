package data_access.profile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import entity.TriggerCategory;
import entity.TriggerProfile;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;

/**
 * Wraps the account-settings storage and also keeps the profile picture the user picked.
 *
 * <p>Decorator pattern: every call goes to the wrapped storage unchanged; only
 * {@link #saveAccountSettings} does one extra step afterwards. The wrapped Supabase storage
 * does not need to know about pictures at all.</p>
 */
public class ProfilePictureSavingTriggerProfileDataAccessObject
        implements TriggerProfileDataAccessInterface {

    private final TriggerProfileDataAccessInterface settings;
    private final LocalProfilePictureStore pictures;
    private final Supplier<String> currentUserId;

    /**
     * Creates the decorator.
     *
     * @param settings      the storage that saves username, password and preferences
     * @param pictures      where profile pictures are kept
     * @param currentUserId gives the logged-in user's id, or null when nobody is logged in
     */
    public ProfilePictureSavingTriggerProfileDataAccessObject(
            TriggerProfileDataAccessInterface settings,
            LocalProfilePictureStore pictures,
            Supplier<String> currentUserId) {
        this.settings = Objects.requireNonNull(settings);
        this.pictures = Objects.requireNonNull(pictures);
        this.currentUserId = Objects.requireNonNull(currentUserId);
    }

    @Override
    public String getCurrentUsername() {
        return settings.getCurrentUsername();
    }

    @Override
    public List<TriggerCategory> getAvailableTriggerCategories() {
        return settings.getAvailableTriggerCategories();
    }

    @Override
    public TriggerProfile getTriggerProfile(String username) {
        return settings.getTriggerProfile(username);
    }

    @Override
    public void saveTriggerProfile(String username, TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {
        settings.saveTriggerProfile(username, triggerProfile);
    }

    /**
     * Saves the account settings first; only if that works, stores the newly chosen picture.
     *
     * @throws TriggerProfileDataAccessException if the settings or the picture cannot be saved
     */
    @Override
    public void saveAccountSettings(String currentUsername, String newUsername, String newPassword,
                                    String selectedProfilePicturePath, TriggerProfile triggerProfile)
            throws TriggerProfileDataAccessException {
        settings.saveAccountSettings(currentUsername, newUsername, newPassword,
                selectedProfilePicturePath, triggerProfile);

        if (selectedProfilePicturePath == null || selectedProfilePicturePath.isBlank()) {
            return;
        }
        final String userId = currentUserId.get();
        if (userId == null) {
            throw new TriggerProfileDataAccessException(
                    "You must be logged in to change your profile picture.");
        }
        try {
            pictures.save(userId, selectedProfilePicturePath);
        }
        catch (IOException exception) {
            throw new TriggerProfileDataAccessException(
                    "Your settings were saved, but the profile picture could not be saved: "
                            + exception.getMessage());
        }
    }
}
