package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import entity.TriggerCategory;
import entity.TriggerProfile;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessException;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;

class ProfilePictureSavingTriggerProfileDataAccessObjectTest {

    @Test
    void savingSettingsWithAPictureStoresThePicture() throws Exception {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
        final RecordingSettings settings = new RecordingSettings(false);
        final ProfilePictureSavingTriggerProfileDataAccessObject dao =
                new ProfilePictureSavingTriggerProfileDataAccessObject(settings, store, () -> "user-1");

        dao.saveAccountSettings("seph", "seph", "", picture(folder).toString(), new TriggerProfile());

        assertEquals(1, settings.accountSaves);
        assertTrue(store.find("user-1") != null);
    }

    @Test
    void savingSettingsWithoutAPictureKeepsTheOldPicture() throws Exception {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
        final String old = store.save("user-1", picture(folder).toString());
        final ProfilePictureSavingTriggerProfileDataAccessObject dao =
                new ProfilePictureSavingTriggerProfileDataAccessObject(
                        new RecordingSettings(false), store, () -> "user-1");

        dao.saveAccountSettings("seph", "seph", "", null, new TriggerProfile());

        assertEquals(old, store.find("user-1"));
    }

    @Test
    void pictureIsNotStoredWhenTheSettingsFailToSave() throws Exception {
        final Path folder = Files.createTempDirectory("pictures");
        final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
        final ProfilePictureSavingTriggerProfileDataAccessObject dao =
                new ProfilePictureSavingTriggerProfileDataAccessObject(
                        new RecordingSettings(true), store, () -> "user-1");
        final String chosen = picture(folder).toString();

        assertThrows(TriggerProfileDataAccessException.class, () ->
                dao.saveAccountSettings("seph", "seph", "", chosen, new TriggerProfile()));
        assertNull(store.find("user-1"));
    }

    @Test
    void otherCallsGoStraightToTheWrappedStorage() throws Exception {
        final RecordingSettings settings = new RecordingSettings(false);
        final ProfilePictureSavingTriggerProfileDataAccessObject dao =
                new ProfilePictureSavingTriggerProfileDataAccessObject(settings,
                        new LocalProfilePictureStore(Files.createTempDirectory("pictures")), () -> "user-1");

        assertEquals("seph", dao.getCurrentUsername());
        assertEquals(settings.profile, dao.getTriggerProfile("seph"));
        dao.saveTriggerProfile("seph", new TriggerProfile());
        assertEquals(1, settings.profileSaves);
    }

    private static Path picture(Path folder) throws IOException {
        final Path file = folder.resolve("me.png");
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", file.toFile());
        return file;
    }

    private static final class RecordingSettings implements TriggerProfileDataAccessInterface {
        private final boolean failOnSave;
        private final TriggerProfile profile = new TriggerProfile();
        private int accountSaves;
        private int profileSaves;

        private RecordingSettings(boolean failOnSave) {
            this.failOnSave = failOnSave;
        }

        @Override
        public String getCurrentUsername() {
            return "seph";
        }

        @Override
        public List<TriggerCategory> getAvailableTriggerCategories() {
            return List.of();
        }

        @Override
        public TriggerProfile getTriggerProfile(String username) {
            return profile;
        }

        @Override
        public void saveTriggerProfile(String username, TriggerProfile triggerProfile) {
            profileSaves++;
        }

        @Override
        public void saveAccountSettings(String currentUsername, String newUsername, String newPassword,
                                        String selectedProfilePicturePath, TriggerProfile triggerProfile)
                throws TriggerProfileDataAccessException {
            if (failOnSave) {
                throw new TriggerProfileDataAccessException("That username already exists.");
            }
            accountSaves++;
        }
    }
}
