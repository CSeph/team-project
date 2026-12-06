package data_access.supabase;

import java.io.IOException;
import java.util.Objects;
import use_case.account.signup.SignupUserDataAccessInterface;

/** Connects account registration to Supabase Auth and its matching profile record. */
public final class SupabaseSignupUserDataAccessObject implements SignupUserDataAccessInterface {
  private final SupabaseAuthDataAccessObject authDataAccessObject;
  private final SupabaseProfileDataAccessObject profileDataAccessObject;

  /**
   * Shares the existing Auth and profile adapters with the signup use case.
   *
   * @param authDataAccessObject source of registered identities and authenticated sessions
   * @param profileDataAccessObject storage for the account's public profile
   */
  public SupabaseSignupUserDataAccessObject(
      SupabaseAuthDataAccessObject authDataAccessObject,
      SupabaseProfileDataAccessObject profileDataAccessObject) {

    this.authDataAccessObject = Objects.requireNonNull(authDataAccessObject);

    this.profileDataAccessObject = Objects.requireNonNull(profileDataAccessObject);
  }

  @Override
  public void signUp(String username, String password) {
    if (username == null || username.trim().isEmpty()) {
      throw new IllegalArgumentException("Please enter a username.");
    }

    final String trimmedUsername = username.trim();

    try {
      // Check username before creating an authentication account.
      if (profileDataAccessObject.usernameExists(trimmedUsername)) {
        throw new IllegalArgumentException(
            "That username is already taken. Please choose another username.");
      }
      // Create the Supabase Auth account.
      final SupabaseSession session = authDataAccessObject.signUp(trimmedUsername, password);
      // Create the corresponding profile.
      profileDataAccessObject.createProfile(session);
    } catch (IOException exception) {
      throw new IllegalStateException(
          "Could not connect to Supabase. Please try again.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Signup was interrupted. Please try again.", exception);
    }
  }
}
