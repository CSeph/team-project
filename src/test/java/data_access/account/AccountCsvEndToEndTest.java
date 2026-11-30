package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.WarningResponse;
import entity.account.UserFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.account.change_password.ChangePasswordInputData;
import use_case.account.change_password.ChangePasswordInteractor;
import use_case.account.change_password.ChangePasswordOutputBoundary;
import use_case.account.change_password.ChangePasswordOutputData;
import use_case.account.login.LoginInputData;
import use_case.account.login.LoginInteractor;
import use_case.account.login.LoginOutputBoundary;
import use_case.account.login.LoginOutputData;
import use_case.account.signup.SignupInputData;
import use_case.account.signup.SignupInteractor;
import use_case.account.signup.SignupOutputBoundary;
import use_case.account.signup.SignupOutputData;

class AccountCsvEndToEndTest {
  @TempDir Path directory;

  @Test
  void existingUseCasesPersistAndRetrieveCredentialsAndEditablePreferences() throws Exception {
    final FileUserDataAccessObject initial = store();
    final AtomicReference<String> signupResult = new AtomicReference<>();
    final AtomicReference<String> failure = new AtomicReference<>();
    final SignupInteractor signup =
        new SignupInteractor(
            initial,
            new SignupOutputBoundary() {
              @Override
              public void prepareSuccessView(SignupOutputData output) {
                signupResult.set(output.getUsername());
              }

              @Override
              public void prepareFailView(String message) {
                failure.set(message);
              }

              @Override
              public void switchToLoginView() {}
            },
            new UserFactory());
    signup.execute(new SignupInputData("Toby", "original", "original"));
    assertEquals("Toby", signupResult.get());
    signup.execute(new SignupInputData("Toby", "other", "other"));
    assertNotNull(failure.get());
    assertEquals("original", store().get("Toby").getPassword());

    final FileUserDataAccessObject loggedInStore = store();
    final AtomicReference<String> loginResult = new AtomicReference<>();
    final LoginInteractor login =
        new LoginInteractor(
            loggedInStore,
            new LoginOutputBoundary() {
              @Override
              public void prepareSuccessView(LoginOutputData output) {
                loginResult.set(output.getUsername());
              }

              @Override
              public void prepareFailView(String message) {
                failure.set(message);
              }
            });
    login.execute(new LoginInputData("Toby", "wrong"));
    assertNull(loginResult.get());
    assertNull(loggedInStore.getCurrentUsername());
    login.execute(new LoginInputData("Toby", "original"));
    assertEquals("Toby", loginResult.get());
    assertEquals("Toby", loggedInStore.getCurrentUsername());

    final TriggerPreference dog =
        new TriggerPreference(
            new TriggerCategory("153", "a dog dies"),
            SeverityThreshold.HIGH,
            WarningResponse.SKIP_CONTENT);
    dog.selected();
    loggedInStore.addPreference("Toby", dog);
    assertTrue(
        Files.readString(loggedInStore.getPreferencePath()).contains("HIGH,SKIP_CONTENT,true"));
    final FileUserDataAccessObject settingsStore = store();
    assertEquals(1, settingsStore.getPreferences("Toby").size());
    final TriggerPreference edited =
        new TriggerPreference(
            dog.getCategory(), SeverityThreshold.LOW, WarningResponse.SHOW_WARNING);
    edited.selected();
    settingsStore.savePreferences("Toby", List.of(edited));
    assertEquals(
        SeverityThreshold.LOW, store().getPreferences("Toby").get(0).getSeverityThreshold());

    final AtomicReference<String> passwordResult = new AtomicReference<>();
    final ChangePasswordInteractor password =
        new ChangePasswordInteractor(
            settingsStore,
            new ChangePasswordOutputBoundary() {
              @Override
              public void prepareSuccessView(ChangePasswordOutputData output) {
                passwordResult.set(output.getUsername());
              }

              @Override
              public void prepareFailView(String message) {
                failure.set(message);
              }
            },
            new UserFactory());
    password.execute(new ChangePasswordInputData("updated", "Toby"));
    assertEquals("Toby", passwordResult.get());
    final FileUserDataAccessObject finalStore = store();
    assertEquals("updated", finalStore.get("Toby").getPassword());
    assertEquals(1, finalStore.get("Toby").getAccountInfo().getPreferences().size());
    finalStore.removePreference("Toby", dog.getCategory());
    assertTrue(store().getPreferences("Toby").isEmpty());
    loggedInStore.setCurrentUsername(null);
    assertNull(loggedInStore.getCurrentUsername());
  }

  private FileUserDataAccessObject store() {
    return new FileUserDataAccessObject(
        directory.resolve("users.csv").toString(), new UserFactory());
  }
}
