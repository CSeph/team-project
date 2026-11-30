package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FileUserDataAccessObjectTest {
  @TempDir Path directory;

  @Test
  void accountsCredentialsAndSessionRoundTripWithoutPersistingSession() {
    final FileUserDataAccessObject initial = store();
    assertTrue(Files.isRegularFile(initial.getAccountPath()));
    assertEquals(directory.resolve("trigger_preferences.csv"), initial.getPreferencePath());
    assertNull(initial.get("missing"));
    assertFalse(initial.existsByName("missing"));
    initial.save(new User("Toby", "first"));
    initial.setCurrentUsername("Toby");
    assertEquals("Toby", initial.getCurrentUsername());
    assertThrows(IllegalArgumentException.class, () -> initial.setCurrentUsername("missing"));
    assertEquals("Toby", initial.getCurrentUsername());
    initial.setCurrentUsername(null);
    assertNull(initial.getCurrentUsername());
    assertEquals("first", store().get("Toby").getPassword());
    assertNull(store().getCurrentUsername());
  }

  @Test
  void restoresDateStatisticsAndPreferencesAfterPasswordChange() {
    final FileUserDataAccessObject initial = store();
    final TriggerProfile profile = new TriggerProfile(LocalDateTime.of(2025, 1, 2, 3, 4), 7, 8);
    initial.save(new User("Toby", "old", profile));
    initial.addPreference("Toby", preference("153", "dog death", true));
    initial.changePassword(new User("Toby", "new"));
    final User reopened = store().get("Toby");
    assertEquals("new", reopened.getPassword());
    assertEquals(profile.getAccountCreated(), reopened.getAccountInfo().getAccountCreated());
    assertEquals(7, reopened.getAccountInfo().getNumLikes());
    assertEquals(8, reopened.getAccountInfo().getNumMovieRatings());
    assertTrue(
        reopened.getAccountInfo().getPreference(new TriggerCategory("153", "alias")).isSelected());
    reopened.getAccountInfo().increaseLikes();
    assertEquals(7, initial.get("Toby").getAccountInfo().getNumLikes());
    initial.save(reopened);
    assertEquals(8, store().get("Toby").getAccountInfo().getNumLikes());
    assertEquals(1, store().getPreferences("Toby").size());
  }

  @Test
  void addReplaceRemoveAndClearPreferencesArePersistentAndIsolated() {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "one"));
    initial.save(new User("Other", "two"));
    assertTrue(initial.getPreferences("Toby").isEmpty());
    initial.addPreference("Toby", preference("153", "dog death", true));
    initial.addPreference("Toby", preference("153", "updated label", false));
    initial.addPreference("Other", preference("2", "alarms", true));
    assertEquals(1, initial.getPreferences("Toby").size());
    assertEquals(
        "updated label", initial.getPreferences("Toby").get(0).getCategory().getDisplayName());
    assertFalse(store().getPreferences("Toby").get(0).isSelected());
    initial.removePreference("Toby", new TriggerCategory("153", "other name"));
    initial.removePreference("Toby", new TriggerCategory("absent", "absent"));
    assertTrue(store().getPreferences("Toby").isEmpty());
    final List<TriggerPreference> replacement = new ArrayList<>();
    replacement.add(preference("3", "strobe", true));
    initial.savePreferences("Toby", replacement);
    replacement.clear();
    assertEquals("3", store().getPreferences("Toby").get(0).getCategory().getName());
    initial.savePreferences("Toby", List.of());
    assertTrue(store().getPreferences("Toby").isEmpty());
    assertEquals("2", store().getPreferences("Other").get(0).getCategory().getName());
  }

  @Test
  void allEnumCombinationsAndSelectionsRoundTrip() {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "password"));
    final List<TriggerPreference> preferences = new ArrayList<>();
    for (SeverityThreshold threshold : SeverityThreshold.values()) {
      for (WarningResponse response : WarningResponse.values()) {
        for (boolean selected : new boolean[] {true, false}) {
          final String id = threshold + "-" + response + "-" + selected;
          final TriggerPreference preference =
              new TriggerPreference(new TriggerCategory(id, id), threshold, response);
          if (selected) {
            preference.selected();
          }
          preferences.add(preference);
        }
      }
    }
    initial.savePreferences("Toby", preferences);
    final List<TriggerPreference> actual = store().getPreferences("Toby");
    assertEquals(18, actual.size());
    for (TriggerPreference expected : preferences) {
      final TriggerPreference saved =
          actual.stream()
              .filter(value -> value.getCategory().equals(expected.getCategory()))
              .findFirst()
              .orElseThrow();
      assertEquals(expected.getSeverityThreshold(), saved.getSeverityThreshold());
      assertEquals(expected.getWarningResponse(), saved.getWarningResponse());
      assertEquals(expected.isSelected(), saved.isSelected());
    }
  }

  @Test
  void unicodeCommaQuotesAndMultilineFieldsRoundTrip() throws Exception {
    final String username = "To,by\n名字 \"A\"";
    final String password = "p,\"word\"\r\nmore";
    final String label = "dog, cat \"harm\"\nline two\r\n犬";
    final FileUserDataAccessObject initial = store();
    initial.save(new User(username, password));
    initial.addPreference(username, preference("custom,\"id\"\n", label, true));
    final FileUserDataAccessObject reopened = store();
    assertEquals(password, reopened.get(username).getPassword());
    assertEquals(label, reopened.getPreferences(username).get(0).getCategory().getDisplayName());
    assertEquals(
        "custom,\"id\"\n", reopened.getPreferences(username).get(0).getCategory().getName());
    assertTrue(Files.readString(initial.getAccountPath()).contains("\"\"A\"\""));
  }

  @Test
  void legacyHeaderAndBomMigrateOnFirstWrite() throws Exception {
    final Path users = directory.resolve("users.csv");
    Files.writeString(users, "\uFEFFusername,password\r\nToby,legacy\r\n");
    final FileUserDataAccessObject initial = store();
    final LocalDateTime created = initial.get("Toby").getAccountInfo().getAccountCreated();
    initial.changePassword(new User("Toby", "new"));
    assertTrue(
        Files.readString(users)
            .startsWith("username,password,account_created,num_likes,num_movie_ratings\r\n"));
    assertEquals("new", store().get("Toby").getPassword());
    assertEquals(created, store().get("Toby").getAccountInfo().getAccountCreated());
  }

  @Test
  void snapshotsAreDefensiveAndPreferencesRequireTheirExplicitPort() {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "password"));
    final TriggerPreference preference = preference("153", "dogs", true);
    initial.addPreference("Toby", preference);
    preference.deselect();
    assertTrue(initial.getPreferences("Toby").get(0).isSelected());
    initial.getPreferences("Toby").get(0).deselect();
    initial.get("Toby").getAccountInfo().removePreference(preference.getCategory());
    assertTrue(initial.getPreferences("Toby").get(0).isSelected());
    assertThrows(UnsupportedOperationException.class, () -> initial.getPreferences("Toby").clear());
    final User premature = new User("Other", "password");
    premature.getAccountInfo().addPreference(preference.getCategory(), preference);
    assertThrows(IllegalArgumentException.class, () -> initial.save(premature));
    assertFalse(initial.existsByName("Other"));
  }

  @Test
  void invalidMutationsLeaveBothDiskAndMemoryUnchanged() throws Exception {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "password"));
    final TriggerPreference preference = preference("153", "dogs", true);
    initial.addPreference("Toby", preference);
    final String before = Files.readString(initial.getPreferencePath());
    assertThrows(
        IllegalArgumentException.class,
        () -> initial.savePreferences("Toby", List.of(preference, preference)));
    assertThrows(IllegalArgumentException.class, () -> initial.savePreferences("Toby", null));
    assertThrows(IllegalArgumentException.class, () -> initial.addPreference("Toby", null));
    assertThrows(IllegalArgumentException.class, () -> initial.removePreference("Toby", null));
    assertThrows(IllegalArgumentException.class, () -> initial.addPreference("absent", preference));
    assertThrows(IllegalArgumentException.class, () -> initial.getPreferences("absent"));
    assertThrows(
        IllegalArgumentException.class,
        () -> initial.changePassword(new User("absent", "password")));
    assertThrows(
        IllegalArgumentException.class,
        () -> initial.addPreference("Toby", preference(" ", "dogs", true)));
    assertThrows(
        IllegalArgumentException.class,
        () -> initial.addPreference("Toby", preference("id", " ", true)));
    assertEquals(before, Files.readString(initial.getPreferencePath()));
    assertEquals(1, initial.getPreferences("Toby").size());
  }

  @Test
  void failedWritesRetainPreviousMemoryAndDiskAndRemoveTemporaryFiles() throws Exception {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "original"));
    initial.addPreference("Toby", preference("153", "dogs", true));
    final String accountsBefore = Files.readString(initial.getAccountPath());
    final String preferencesBefore = Files.readString(initial.getPreferencePath());
    assertThrows(
        IllegalStateException.class,
        () -> initial.changePassword(new User("Toby", "x".repeat(8_000_001))));
    assertThrows(
        IllegalStateException.class,
        () ->
            initial.savePreferences("Toby", List.of(preference("2", "x".repeat(8_000_001), true))));
    assertEquals("original", initial.get("Toby").getPassword());
    assertEquals("153", initial.getPreferences("Toby").get(0).getCategory().getName());
    assertEquals(accountsBefore, Files.readString(initial.getAccountPath()));
    assertEquals(preferencesBefore, Files.readString(initial.getPreferencePath()));
    try (Stream<Path> files = Files.list(directory)) {
      assertFalse(files.anyMatch(path -> path.toString().endsWith(".tmp")));
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "wrong,password\nToby,pass\n",
        "username,password\nToby\n",
        "username,password\n\"Toby,pass",
        "username,password\n\"Toby\"junk,pass\n",
        "username,password\nTo\"by,pass\n",
        "username,password\nToby,pass\nToby,other\n",
        "username,password\n,pass\n",
        "username,password\nToby,\n",
        "username,password,account_created,num_likes,num_movie_ratings\nToby,p,invalid,0,0\n",
        "username,password,account_created,num_likes,num_movie_ratings\n"
            + "Toby,p,2026-01-01T00:00,-1,0\n",
        "username,password,account_created,num_likes,num_movie_ratings\n"
            + "Toby,p,2026-01-01T00:00,0,x\n"
      })
  void malformedAccountFilesAreReportedWithoutOverwriting(String malformed) throws Exception {
    final Path users = directory.resolve("users.csv");
    Files.writeString(users, malformed);
    assertThrows(IllegalStateException.class, this::store);
    assertEquals(malformed, Files.readString(users));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "wrong,header\n",
        "Unknown,153,dogs,LOW,SHOW_WARNING,true\n",
        "Toby,153,dogs,INVALID,SHOW_WARNING,true\n",
        "Toby,153,dogs,LOW,INVALID,true\n",
        "Toby,153,dogs,LOW,SHOW_WARNING,yes\n",
        "Toby,,dogs,LOW,SHOW_WARNING,true\n",
        "Toby,153,,LOW,SHOW_WARNING,true\n",
        "Toby,153,dogs,LOW,SHOW_WARNING,true\nToby,153,dogs,HIGH,SKIP_CONTENT,false\n"
      })
  void malformedPreferenceFilesAreReportedWithoutOverwriting(String malformed) throws Exception {
    final FileUserDataAccessObject initial = store();
    initial.save(new User("Toby", "password"));
    final String text =
        malformed.isEmpty() || malformed.startsWith("wrong")
            ? malformed
            : "username,trigger_id,trigger_name,severity_threshold,warning_response,selected\n"
                + malformed;
    Files.writeString(initial.getPreferencePath(), text);
    assertThrows(IllegalStateException.class, this::store);
    assertEquals(text, Files.readString(initial.getPreferencePath()));
  }

  @Test
  void rejectsStorageAliasesDirectoriesAndSymlinks() throws Exception {
    final Path users = directory.resolve("users.csv");
    assertThrows(
        IllegalArgumentException.class,
        () -> new FileUserDataAccessObject(users.toString(), users.toString(), new UserFactory()));
    Files.createDirectory(users);
    assertThrows(IllegalStateException.class, this::store);
    Files.delete(users);
    final Path real = directory.resolve("real.csv");
    Files.writeString(real, "username,password\nToby,password\n");
    Files.createSymbolicLink(users, real);
    assertThrows(IllegalStateException.class, this::store);
    assertTrue(Files.readString(real).contains("Toby,password"));
  }

  private FileUserDataAccessObject store() {
    return new FileUserDataAccessObject(
        directory.resolve("users.csv").toString(), new UserFactory());
  }

  private TriggerPreference preference(String id, String label, boolean selected) {
    final TriggerPreference result =
        new TriggerPreference(
            new TriggerCategory(id, label), SeverityThreshold.MEDIUM, WarningResponse.SHOW_WARNING);
    if (selected) {
      result.selected();
    }
    return result;
  }
}
