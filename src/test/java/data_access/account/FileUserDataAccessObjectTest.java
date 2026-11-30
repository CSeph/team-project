package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import entity.account.User;
import entity.account.UserFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Integration coverage for the team's shared account CSV and the preference compatibility port. */
class FileUserDataAccessObjectTest {
  @TempDir Path directory;
  private FileUserDataAccessObject accounts;
  private TriggerPreferencesAdapter preferences;

  @BeforeEach
  void openSharedStorage() {
    accounts = store();
    accounts.save(new User("Toby", "initial"));
    accounts.save(new User("Other", "other"));
    preferences = new TriggerPreferencesAdapter(accounts);
  }

  @Test
  void initializesTheTeamsExistingTablesAndReopensAccountsLoggedOut() throws Exception {
    assertEquals(
        "username,password,profilePicturePath",
        Files.readAllLines(directory.resolve("users.csv")).get(0));
    assertEquals(
        List.of("username,trigger,severity,response"),
        Files.readAllLines(directory.resolve("trigger_preferences.csv")));
    assertTrue(Files.isDirectory(directory.resolve("profile_pictures")));
    accounts.setCurrentUsername("Toby");
    assertEquals("Toby", accounts.getCurrentUsername());
    assertNull(store().getCurrentUsername());
    assertEquals("initial", store().get("Toby").getPassword());
    assertTrue(preferences.getPreferences("Toby").isEmpty());
  }

  @Test
  void acceptsLegacyTwoColumnAccountsAndKeepsProfilePicturesOnPasswordChanges() throws Exception {
    final Path legacy = directory.resolve("legacy/users.csv");
    Files.createDirectories(legacy.getParent());
    Files.writeString(legacy, "username,password\nLegacy,original\n");
    final FileUserDataAccessObject data =
        new FileUserDataAccessObject(legacy.toString(), new UserFactory());
    data.get("Legacy").setProfilePicturePath("existing-picture.png");
    data.changePassword(new User("Legacy", "updated"));
    final FileUserDataAccessObject reopened =
        new FileUserDataAccessObject(legacy.toString(), new UserFactory());
    assertEquals("updated", reopened.get("Legacy").getPassword());
    assertEquals("existing-picture.png", reopened.get("Legacy").getProfilePicturePath());
  }

  @Test
  void selectedPreferencesRoundTripEverySeverityAndResponseWithoutCrossUserLeakage() {
    for (SeverityThreshold severity : SeverityThreshold.values()) {
      for (WarningResponse response : WarningResponse.values()) {
        final TriggerPreference input = preference("blood", severity, response, true);
        preferences.addPreference("Toby", input);
        final List<TriggerPreference> loaded = adaptedStore().getPreferences("Toby");
        assertEquals(1, loaded.size());
        assertEquals("Blood", loaded.get(0).getCategory().getDisplayName());
        assertEquals(severity, loaded.get(0).getSeverityThreshold());
        assertEquals(response, loaded.get(0).getWarningResponse());
        assertTrue(loaded.get(0).isSelected());
        assertTrue(adaptedStore().getPreferences("Other").isEmpty());
      }
    }
  }

  @Test
  void replacementAndReadsAreIndependentWhileOnlySelectedRowsPersist() {
    final TriggerPreference selected = preference("blood", true);
    final TriggerPreference unselected = preference("spiders", false);
    final List<TriggerPreference> input = new ArrayList<>(List.of(selected, unselected));
    preferences.savePreferences("Toby", input);
    input.clear();
    final List<TriggerPreference> result = preferences.getPreferences("Toby");
    assertEquals(2, result.size());
    assertNotSame(selected, result.get(0));
    assertThrows(UnsupportedOperationException.class, result::clear);
    result.get(1).selected();
    assertFalse(preferences.getPreferences("Toby").get(1).isSelected());
    final List<TriggerPreference> persisted = adaptedStore().getPreferences("Toby");
    assertEquals(1, persisted.size());
    assertEquals("blood", persisted.get(0).getCategory().getName());
  }

  @Test
  void duplicateUnsupportedOrMissingSelectionsAreRejectedBeforeChangingStorage() throws Exception {
    preferences.addPreference("Toby", preference("blood", true));
    final String before = Files.readString(directory.resolve("trigger_preferences.csv"));
    assertThrows(IllegalArgumentException.class, () -> preferences.savePreferences("Toby", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> preferences.savePreferences("Toby", Arrays.asList((TriggerPreference) null)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            preferences.savePreferences(
                "Toby", List.of(preference("blood", true), preference("blood", false))));
    assertThrows(
        IllegalArgumentException.class,
        () -> preferences.addPreference("Toby", preference("unsupported-api-id", true)));
    assertThrows(IllegalArgumentException.class, () -> preferences.addPreference("Toby", null));
    assertThrows(IllegalArgumentException.class, () -> preferences.removePreference("Toby", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> preferences.removePreference("Toby", new TriggerCategory("unsupported", "Unknown")));
    for (String username : new String[] {null, "", "  ", "Missing"}) {
      assertThrows(IllegalArgumentException.class, () -> preferences.getPreferences(username));
      assertThrows(
          IllegalArgumentException.class,
          () -> preferences.savePreferences(username, List.of(preference("blood", true))));
    }
    assertEquals(before, Files.readString(directory.resolve("trigger_preferences.csv")));
    assertEquals(1, preferences.getPreferences("Toby").size());
  }

  @Test
  void insertUpdateRemoveAndClearPreserveOtherAccountsAndCategories() {
    preferences.addPreference("Toby", preference("blood", true));
    preferences.addPreference("Toby", preference("spiders", true));
    preferences.addPreference("Other", preference("blood", true));
    preferences.addPreference(
        "Toby", preference("blood", SeverityThreshold.HIGH, WarningResponse.SKIP_CONTENT, true));
    assertEquals(2, preferences.getPreferences("Toby").size());
    assertEquals(
        SeverityThreshold.HIGH,
        adaptedStore().getPreferences("Toby").get(0).getSeverityThreshold());
    preferences.removePreference("Toby", new TriggerCategory("blood", "Other display name"));
    preferences.removePreference("Toby", new TriggerCategory("blood", "Blood"));
    assertEquals("spiders", adaptedStore().getPreferences("Toby").get(0).getCategory().getName());
    assertEquals("blood", adaptedStore().getPreferences("Other").get(0).getCategory().getName());
    preferences.savePreferences("Toby", List.of());
    assertTrue(adaptedStore().getPreferences("Toby").isEmpty());
    assertEquals(1, adaptedStore().getPreferences("Other").size());
  }

  @Test
  void failureFromTheSharedProviderDoesNotMutateItsOriginalInMemoryProfile() throws Exception {
    preferences.addPreference("Toby", preference("blood", true));
    final TriggerProfile previous = accounts.getTriggerProfile("Toby");
    final String before = Files.readString(directory.resolve("trigger_preferences.csv"));
    Files.delete(directory.resolve("users.csv"));
    Files.createDirectory(directory.resolve("users.csv"));
    assertThrows(
        IllegalStateException.class,
        () -> preferences.removePreference("Toby", new TriggerCategory("blood", "Blood")));
    assertEquals(previous, accounts.getTriggerProfile("Toby"));
    assertEquals(1, preferences.getPreferences("Toby").size());
    assertEquals(before, Files.readString(directory.resolve("trigger_preferences.csv")));
  }

  private FileUserDataAccessObject store() {
    return new FileUserDataAccessObject(
        directory.resolve("users.csv").toString(), new UserFactory());
  }

  private TriggerPreferencesAdapter adaptedStore() {
    return new TriggerPreferencesAdapter(store());
  }

  private static TriggerPreference preference(String id, boolean selected) {
    return preference(id, SeverityThreshold.LOW, WarningResponse.SHOW_WARNING, selected);
  }

  private static TriggerPreference preference(
      String id, SeverityThreshold severity, WarningResponse response, boolean selected) {
    final TriggerPreference preference =
        new TriggerPreference(new TriggerCategory(id, "Caller label"), severity, response);
    if (selected) {
      preference.selected();
    }
    return preference;
  }
}
