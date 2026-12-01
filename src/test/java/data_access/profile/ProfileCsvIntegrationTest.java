package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.account.FileUserDataAccessObject;
import data_access.account.TriggerPreferencesAdapter;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import entity.account.UserFactory;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Confirms preferences and the existing profile adapter share the team's active account store. */
@Tag("integration")
class ProfileCsvIntegrationTest {
  @TempDir Path directory;

  /**
   * Checks behavior with two temporary accounts and a selected supported trigger.
   *
   * <ul>
   *   <li>Input: two temporary accounts and a selected supported trigger.
   *   <li>Action: write through the compatibility adapter, reopen, then clear through the settings
   *       port.
   *   <li>Output: both ports observe the same persisted selections without cross-user leakage.
   * </ul>
   */
  @Test
  void compatibilitySelectionsReloadFromTheSameAccountSettingsTable() throws Exception {
    final UserFactory factory = new UserFactory();
    final String path = directory.resolve("users.csv").toString();
    FileUserDataAccessObject accounts = new FileUserDataAccessObject(path, factory);
    accounts.save(factory.create("Toby", "demo"));
    accounts.save(factory.create("Other", "demo"));
    final TriggerPreference selected =
        new TriggerPreference(
            new TriggerCategory("blood", "Blood"),
            SeverityThreshold.HIGH,
            WarningResponse.SHOW_WARNING);
    selected.selected();
    new TriggerPreferencesAdapter(accounts).addPreference("Toby", selected);

    accounts = new FileUserDataAccessObject(path, factory);
    final TriggerPreferencesAdapter compatibility = new TriggerPreferencesAdapter(accounts);
    assertEquals(1, compatibility.getPreferences("Toby").size());
    assertTrue(compatibility.getPreferences("Other").isEmpty());
    final TriggerProfile settingsCopy = new TriggerProfile(accounts.getTriggerProfile("Toby"));
    settingsCopy.setPreferences(java.util.Map.of());
    accounts.saveTriggerProfile("Toby", settingsCopy);
    assertTrue(compatibility.getPreferences("Toby").isEmpty());
    assertTrue(
        new TriggerPreferencesAdapter(new FileUserDataAccessObject(path, factory))
            .getPreferences("Toby")
            .isEmpty());
  }

  /**
   * Checks behavior with an account provider and a separate injected profile-content provider.
   *
   * <ul>
   *   <li>Input: an account provider and a separate injected profile-content provider.
   *   <li>Action: sign in and out while reading preferences, reviews, and saved movies.
   *   <li>Output: session identity comes from accounts and existing profile contents still delegate
   *       unchanged.
   * </ul>
   */
  @Test
  void existingProfileAdapterRetainsItsSessionAndInjectedProviderContract() {
    final UserFactory factory = new UserFactory();
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), factory);
    accounts.save(factory.create("Toby", "demo"));
    final InMemoryProfileDataAccessObject provider =
        new InMemoryProfileDataAccessObject(
            "provider-user", List.of("Injected preference"), List.of("Existing review"), List.of());
    final LoggedInUserProfileDataAccessObject profile =
        new LoggedInUserProfileDataAccessObject(accounts, provider);
    assertNull(profile.getCurrentUsername());
    accounts.setCurrentUsername("Toby");
    assertEquals("Toby", profile.getCurrentUsername());
    assertEquals(
        provider.getTriggerPreferenceSummaries("Toby"),
        profile.getTriggerPreferenceSummaries("Toby"));
    assertEquals(List.of("Existing review"), profile.getReviews("Toby"));
    assertTrue(profile.getSavedMovies("Toby").isEmpty());
    accounts.setCurrentUsername(null);
    assertNull(profile.getCurrentUsername());
  }
}
