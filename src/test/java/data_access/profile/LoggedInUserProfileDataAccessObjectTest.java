package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;

class LoggedInUserProfileDataAccessObjectTest {

  private final Map<String, TriggerProfile> saved = new HashMap<>();

  private final LoggedInUserProfileDataAccessObject dao =
      new LoggedInUserProfileDataAccessObject(
          () -> "seph",
          () -> "user-1",
          new FakeTriggerProfiles(),
          InMemoryProfileDataAccessObject.withSampleUser(),
          null);

  @Test
  void reviewsComeFromTheCommunityActivityOfTheSignedInUserOnly() {
    final LoggedInUserProfileDataAccessObject withActivity =
        new LoggedInUserProfileDataAccessObject(
            () -> "seph",
            () -> "user-1",
            new FakeTriggerProfiles(),
            InMemoryProfileDataAccessObject.withSampleUser(),
            null,
            username -> List.of("Arrival (2016): Added a Blood warning"));

    assertEquals(List.of("Arrival (2016): Added a Blood warning"), withActivity.getReviews("seph"));
    assertTrue(withActivity.getReviews("someone-else").isEmpty());
  }

  @Test
  void usernameComesFromTheSession() {
    assertEquals("seph", dao.getCurrentUsername());
  }

  @Test
  void showsTheSavedPreferencesNotTheSampleOnes() {
    final TriggerProfile profile = new TriggerProfile();
    profile.addPreference(
        category("violence", "Violence"),
        chosen("violence", "Violence", SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING));
    profile.addPreference(
        category("clowns", "Clowns"),
        chosen("clowns", "Clowns", SeverityThreshold.HIGH, WarningResponse.SKIP_CONTENT));
    saved.put("seph", profile);

    assertEquals(
        List.of("Clowns: High threshold, skip content", "Violence: Medium threshold, show warning"),
        dao.getTriggerPreferenceSummaries("seph"));
  }

  @Test
  void unselectedPreferencesAreLeftOut() {
    final TriggerProfile profile = new TriggerProfile();
    profile.addPreference(
        category("heights", "Heights"),
        new TriggerPreference(
            category("heights", "Heights"), SeverityThreshold.LOW, WarningResponse.MUTE_CONTENT));
    saved.put("seph", profile);

    assertTrue(dao.getTriggerPreferenceSummaries("seph").isEmpty());
  }

  @Test
  void userWithoutSavedPreferencesSeesAnEmptyList() {
    assertTrue(dao.getTriggerPreferenceSummaries("nobody").isEmpty());
  }

  @Test
  void profilePictureComesFromThePictureStoreByUserId() throws IOException {
    final Path folder = Files.createTempDirectory("pictures");
    final LocalProfilePictureStore store = new LocalProfilePictureStore(folder.resolve("store"));
    final Path picture = folder.resolve("me.png");
    ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", picture.toFile());
    final String stored = store.save("user-1", picture.toString());
    final LoggedInUserProfileDataAccessObject withPictures =
        new LoggedInUserProfileDataAccessObject(
            () -> "seph",
            () -> "user-1",
            new FakeTriggerProfiles(),
            InMemoryProfileDataAccessObject.withSampleUser(),
            store);

    assertEquals(stored, withPictures.getProfilePicturePath("seph"));
  }

  @Test
  void noPictureStoreMeansNoPicture() {
    assertNull(dao.getProfilePicturePath("seph"));
  }

  private static TriggerCategory category(String name, String displayName) {
    return new TriggerCategory(name, displayName);
  }

  private static TriggerPreference chosen(
      String name, String displayName, SeverityThreshold threshold, WarningResponse response) {
    final TriggerPreference preference =
        new TriggerPreference(category(name, displayName), threshold, response);
    preference.selected();
    return preference;
  }

  private final class FakeTriggerProfiles implements TriggerProfileDataAccessInterface {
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
      if (!saved.containsKey(username)) {
        throw new IllegalArgumentException("User does not exist.");
      }
      return saved.get(username);
    }

    @Override
    public void saveTriggerProfile(String username, TriggerProfile triggerProfile) {
      saved.put(username, triggerProfile);
    }

    @Override
    public void saveAccountSettings(
        String currentUsername,
        String newUsername,
        String newPassword,
        String selectedProfilePicturePath,
        TriggerProfile triggerProfile) {}
  }
}
