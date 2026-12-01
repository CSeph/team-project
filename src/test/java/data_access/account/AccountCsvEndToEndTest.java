package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import entity.account.User;
import entity.account.UserFactory;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.account.change_password.ChangePasswordInputData;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.change_password.ChangePasswordOutputData;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputData;
import use_case.account.edit_trigger_profile.EditTriggerProfileInteractor;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputData;
import use_case.account.login.LoginInputData;
import use_case.account.login.LoginInteractor;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.login.LoginOutputData;
import use_case.account.logout.LogoutInteractor;
import use_case.account.logout.LogoutOutputBoundary;
import use_case.account.logout.LogoutOutputData;
import use_case.account.signup.SignupInputData;
import use_case.account.signup.SignupInteractor;
import use_case.account.signup.SignupOutputBoundary;
import use_case.account.signup.SignupOutputData;

/** Exercises the unchanged signup, login, password, settings, and logout rules with real CSVs. */
class AccountCsvEndToEndTest {
  @TempDir Path directory;

  /**
   * Checks behavior with temporary shared account tables and the real signup, login, password, and
   * logout interactors.
   *
   * <ul>
   *   <li>Input: temporary shared account tables and the real signup, login, password, and logout
   *       interactors.
   *   <li>Action: create an account, reject duplicate and invalid login, edit preferences and
   *       password, reload, and log out.
   *   <li>Output: credentials and selections persist while old credentials and the ended session
   *       are rejected.
   * </ul>
   */
  @Test
  void existingUseCasesPersistCredentialsAndEditablePreferencesAcrossReloads() throws Exception {
    final FileUserDataAccessObject initial = store();
    final Results signupResults = new Results();
    final SignupInteractor signup = new SignupInteractor(initial, signupResults, new UserFactory());
    signup.execute(new SignupInputData("Toby", "original", "original"));
    assertEquals("Toby", signupResults.username);
    assertEquals("Toby", initial.getCurrentUsername());
    signup.execute(new SignupInputData("Toby", "other", "other"));
    assertNotNull(signupResults.error);
    assertEquals("original", store().get("Toby").getPassword());

    final FileUserDataAccessObject loggedInStore = store();
    final Results loginResults = new Results();
    final LoginInteractor login = new LoginInteractor(loggedInStore, loginResults);
    login.execute(new LoginInputData("Toby", "wrong"));
    assertNull(loginResults.username);
    assertNull(loggedInStore.getCurrentUsername());
    login.execute(new LoginInputData("Toby", "original"));
    assertEquals("Toby", loginResults.username);
    assertEquals("Toby", loggedInStore.getCurrentUsername());

    final TriggerPreference selected = selected("blood", SeverityThreshold.HIGH);
    new TriggerPreferencesAdapter(loggedInStore).addPreference("Toby", selected);
    assertTrue(
        Files.readString(directory.resolve("trigger_preferences.csv"))
            .contains("blood,HIGH,SHOW_WARNING"));
    final FileUserDataAccessObject settingsStore = store();
    final TriggerPreferencesAdapter preferences = new TriggerPreferencesAdapter(settingsStore);
    assertEquals(1, preferences.getPreferences("Toby").size());
    preferences.savePreferences("Toby", List.of(selected("blood", SeverityThreshold.LOW)));
    assertEquals(
        SeverityThreshold.LOW,
        new TriggerPreferencesAdapter(store())
            .getPreferences("Toby")
            .get(0)
            .getSeverityThreshold());

    final Results passwordResults = new Results();
    new ChangePasswordInteractor(settingsStore, passwordResults, new UserFactory())
        .execute(new ChangePasswordInputData("updated", "Toby"));
    assertEquals("Toby", passwordResults.username);
    final FileUserDataAccessObject finalStore = store();
    assertEquals("updated", finalStore.get("Toby").getPassword());
    final TriggerPreferencesAdapter finalPreferences = new TriggerPreferencesAdapter(finalStore);
    assertEquals(1, finalPreferences.getPreferences("Toby").size());
    finalPreferences.removePreference("Toby", selected.getCategory());
    assertTrue(new TriggerPreferencesAdapter(store()).getPreferences("Toby").isEmpty());
    final Results logoutResults = new Results();
    new LogoutInteractor(loggedInStore, logoutResults).execute();
    assertTrue(logoutResults.loggedOut);
    assertNull(loggedInStore.getCurrentUsername());
  }

  /**
   * Checks behavior with a signed-in account with a saved trigger preference.
   *
   * <ul>
   *   <li>Input: a signed-in account with a saved trigger preference.
   *   <li>Action: load settings, rename the account, edit its password and preferences, and reopen
   *       storage.
   *   <li>Output: the same account object is retained and the renamed credentials and selections
   *       persist.
   * </ul>
   */
  @Test
  void mainSettingsRenameAndPasswordEditingReuseTheSameAccountAndPreferenceStorage() {
    final FileUserDataAccessObject accounts = store();
    accounts.save(new User("Toby", "original"));
    accounts.setCurrentUsername("Toby");
    new TriggerPreferencesAdapter(accounts)
        .addPreference("Toby", selected("blood", SeverityThreshold.HIGH));
    final User original = accounts.get("Toby");
    final Results output = new Results();
    final EditTriggerProfileInteractor settings =
        new EditTriggerProfileInteractor(accounts, output);
    settings.loadPreferences();
    assertEquals("Toby", output.profile.getUsername());
    final TriggerProfile edited = output.profile.getTriggerProfile();
    final TriggerPreference clowns = selected("clowns", SeverityThreshold.LOW);
    edited.addPreference(clowns.getCategory(), clowns);
    assertEquals(1, accounts.getTriggerProfile("Toby").getPreferences().size());
    settings.savePreferences(
        new EditTriggerProfileInputData("Toby", "Renamed", "updated", null, edited));
    assertTrue(output.saved);
    assertSame(original, accounts.get("Renamed"));
    assertNull(accounts.get("Toby"));
    assertEquals("Renamed", accounts.getCurrentUsername());
    final FileUserDataAccessObject reopened = store();
    assertEquals("updated", reopened.get("Renamed").getPassword());
    assertEquals(2, new TriggerPreferencesAdapter(reopened).getPreferences("Renamed").size());
    assertThrows(
        IllegalArgumentException.class,
        () -> new TriggerPreferencesAdapter(reopened).getPreferences("Toby"));
    assertNull(reopened.getCurrentUsername());
  }

  /**
   * Checks behavior with two existing accounts and settings requests with a stale owner, taken
   * name, or missing image.
   *
   * <ul>
   *   <li>Input: two existing accounts and settings requests with a stale owner, taken name, or
   *       missing image.
   *   <li>Action: submit each invalid settings update.
   *   <li>Output: the original session, account names, passwords, and stored records remain
   *       unchanged.
   * </ul>
   */
  @Test
  void mainSettingsRejectStaleSessionsDuplicateNamesAndUnavailablePictures() {
    final FileUserDataAccessObject accounts = store();
    accounts.save(new User("Toby", "original"));
    accounts.save(new User("Other", "other"));
    accounts.setCurrentUsername("Toby");
    final Results output = new Results();
    final EditTriggerProfileInteractor settings =
        new EditTriggerProfileInteractor(accounts, output);
    final TriggerProfile profile = new TriggerProfile(accounts.getTriggerProfile("Toby"));
    settings.savePreferences(
        new EditTriggerProfileInputData("Other", "Renamed", "x", null, profile));
    assertTrue(output.error.contains("session"));
    settings.savePreferences(new EditTriggerProfileInputData("Toby", "Other", "x", null, profile));
    assertTrue(output.error.contains("already taken"));
    settings.savePreferences(
        new EditTriggerProfileInputData(
            "Toby", "Renamed", "x", directory.resolve("missing.png").toString(), profile));
    assertFalse(output.saved);
    assertEquals("Toby", accounts.getCurrentUsername());
    assertNotNull(accounts.get("Toby"));
    assertNull(accounts.get("Renamed"));
    assertEquals("original", store().get("Toby").getPassword());
    assertEquals("other", store().get("Other").getPassword());
  }

  /**
   * Checks behavior with a selected temporary PNG and an account with edited trigger selections.
   *
   * <ul>
   *   <li>Input: a selected temporary PNG and an account with edited trigger selections.
   *   <li>Action: save settings with a new username, password, and picture.
   *   <li>Output: the picture is copied into managed storage and reopened account details retain it
   *       and the selections.
   * </ul>
   */
  @Test
  void mainSettingsCopyProfilePicturesAndKeepRenamedAccountSelections() throws Exception {
    final FileUserDataAccessObject accounts = store();
    final User original = new User("Toby", "original");
    accounts.save(original);
    accounts.setCurrentUsername("Toby");
    final Path source = directory.resolve("selected.png");
    ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", source.toFile());
    final TriggerProfile profile = new TriggerProfile(original.getAccountInfo());
    final TriggerPreference blood = selected("blood", SeverityThreshold.HIGH);
    profile.addPreference(blood.getCategory(), blood);
    final Results output = new Results();
    new EditTriggerProfileInteractor(accounts, output)
        .savePreferences(
            new EditTriggerProfileInputData(
                "Toby", "Renamed", "updated", source.toString(), profile));
    assertTrue(output.saved);
    assertSame(original, accounts.get("Renamed"));
    assertTrue(Files.exists(source));
    final Path copied = Path.of(accounts.get("Renamed").getProfilePicturePath());
    assertEquals(directory.resolve("profile_pictures"), copied.getParent());
    assertTrue(Files.isRegularFile(copied));
    final FileUserDataAccessObject reopened = store();
    assertEquals(copied.toString(), reopened.get("Renamed").getProfilePicturePath());
    assertEquals("updated", reopened.get("Renamed").getPassword());
    assertEquals(1, new TriggerPreferencesAdapter(reopened).getPreferences("Renamed").size());
  }

  private FileUserDataAccessObject store() {
    return new FileUserDataAccessObject(
        directory.resolve("users.csv").toString(), new UserFactory());
  }

  private static TriggerPreference selected(String name, SeverityThreshold severity) {
    final TriggerPreference preference =
        new TriggerPreference(
            new TriggerCategory(name, name), severity, WarningResponse.SHOW_WARNING);
    preference.selected();
    return preference;
  }

  private static final class Results
      implements SignupOutputBoundary,
          LoginOutputBoundary,
          ChangePasswordOutputBoundary,
          LogoutOutputBoundary,
          EditTriggerProfileOutputBoundary {
    private String username;
    private String error;
    private EditTriggerProfileOutputData profile;
    private boolean saved;
    private boolean loggedOut;

    @Override
    public void prepareSuccessView(SignupOutputData output) {
      username = output.getUsername();
    }

    @Override
    public void prepareSuccessView(LoginOutputData output) {
      username = output.getUsername();
    }

    @Override
    public void prepareSuccessView(ChangePasswordOutputData output) {
      username = output.getUsername();
    }

    @Override
    public void prepareSuccessView(LogoutOutputData output) {
      loggedOut = true;
    }

    @Override
    public void prepareSuccessView(EditTriggerProfileOutputData output) {
      profile = output;
    }

    @Override
    public void prepareSaveSuccessView() {
      saved = true;
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }

    @Override
    public void switchToLoginView() {}

    @Override
    public void switchToSignupView() {}

    @Override
    public void switchToSearchMovieView() {}
  }
}
