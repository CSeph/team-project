package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.account.FileUserDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.account.UserFactory;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.mainpage_overview.ProfileDataAccessException;

@Tag("integration")
class ProfileCsvIntegrationTest {
  @TempDir Path directory;

  @Test
  void existingProfileAdapterReadsPersistedSelectionsInsteadOfAnotherUsersSamplePreferences() {
    final UserFactory factory = new UserFactory();
    final String path = directory.resolve("users.csv").toString();
    FileUserDataAccessObject accounts = new FileUserDataAccessObject(path, factory);
    accounts.save(factory.create("Toby", "demo"));
    accounts.save(factory.create("Other", "demo"));
    final TriggerPreference selected =
        new TriggerPreference(
            new TriggerCategory("ddd:1", "Animal death"),
            SeverityThreshold.HIGH,
            WarningResponse.SHOW_WARNING);
    selected.selected();
    accounts.addPreference("Toby", selected);
    accounts.addPreference(
        "Toby",
        new TriggerPreference(
            new TriggerCategory("ddd:2", "Deselected"),
            SeverityThreshold.LOW,
            WarningResponse.MUTE_CONTENT));
    accounts = new FileUserDataAccessObject(path, factory);
    final LoggedInUserProfileDataAccessObject adapter =
        new LoggedInUserProfileDataAccessObject(
            accounts, InMemoryProfileDataAccessObject.withSampleUser());
    assertEquals(
        java.util.List.of("Animal death: HIGH, SHOW_WARNING"),
        adapter.getTriggerPreferenceSummaries("Toby"));
    assertTrue(adapter.getTriggerPreferenceSummaries("Other").isEmpty());
    assertThrows(
        ProfileDataAccessException.class, () -> adapter.getTriggerPreferenceSummaries("missing"));
    assertFalse(adapter.getReviews("Toby").isEmpty());
    assertFalse(adapter.getSavedMovies("Toby").isEmpty());
  }
}
