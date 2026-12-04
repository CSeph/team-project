package data_access.supabase;

import java.io.IOException;
import java.util.Objects;

import use_case.account.login.LoginAuthenticationDataAccessInterface;

/**
 * Supabase data access object for login authentication.
 */
public final class SupabaseLoginUserDataAccessObject
        implements LoginAuthenticationDataAccessInterface {

    private final SupabaseAuthDataAccessObject authDataAccessObject;

    public SupabaseLoginUserDataAccessObject(
            SupabaseAuthDataAccessObject authDataAccessObject) {
        this.authDataAccessObject =
                Objects.requireNonNull(authDataAccessObject);
    }

    @Override
    public void authenticate(String username, String password) {
        try {
            authDataAccessObject.login(username, password);
        }
        catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw new IllegalStateException(
                    "Could not connect to Supabase.",
                    exception);
        }
    }
}