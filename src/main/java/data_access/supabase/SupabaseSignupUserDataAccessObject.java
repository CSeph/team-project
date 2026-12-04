package data_access.supabase;

import java.io.IOException;
import java.util.Objects;

import use_case.account.signup.SignupUserDataAccessInterface;

/**
 * Connects the signup use case to Supabase authentication and profiles.
 */
public final class SupabaseSignupUserDataAccessObject
        implements SignupUserDataAccessInterface {

    private final SupabaseAuthDataAccessObject authDataAccessObject;
    private final SupabaseProfileDataAccessObject profileDataAccessObject;

    public SupabaseSignupUserDataAccessObject(
            SupabaseAuthDataAccessObject authDataAccessObject,
            SupabaseProfileDataAccessObject profileDataAccessObject) {

        this.authDataAccessObject = Objects.requireNonNull(
                authDataAccessObject);
        this.profileDataAccessObject = Objects.requireNonNull(
                profileDataAccessObject);
    }

    @Override
    public void signUp(String username, String password) {

        try {
            final SupabaseSession session =
                    authDataAccessObject.signUp(username, password);

            profileDataAccessObject.createProfile(session);
        }
        catch (IOException | InterruptedException exception) {

            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw new IllegalStateException(
                    "Supabase signup or profile creation failed.",
                    exception);
        }
    }
}