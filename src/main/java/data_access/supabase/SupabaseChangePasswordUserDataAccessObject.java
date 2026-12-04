package data_access.supabase;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Objects;

import org.json.JSONObject;

import use_case.account.change_password.ChangePasswordUserDataAccessInterface;

public final class SupabaseChangePasswordUserDataAccessObject
        implements ChangePasswordUserDataAccessInterface {

    private final SupabaseAuthDataAccessObject authDataAccessObject;
    private final SupabaseHttpClient httpClient;

    public SupabaseChangePasswordUserDataAccessObject(
            SupabaseAuthDataAccessObject authDataAccessObject,
            SupabaseHttpClient httpClient) {

        this.authDataAccessObject =
                Objects.requireNonNull(authDataAccessObject);

        this.httpClient = Objects.requireNonNull(httpClient);
    }

    @Override
    public void changePassword(String newPassword) {

        final SupabaseSession session =
                authDataAccessObject.getCurrentSession();

        if (session == null) {
            throw new IllegalStateException(
                    "You must be logged in to change your password.");
        }

        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "New password cannot be empty.");
        }

        final JSONObject body = new JSONObject()
                .put("password", newPassword);

        try {
            final HttpResponse<String> response =
                    httpClient.request(
                            "PUT",
                            "auth/v1/user",
                            session.getAccessToken(),
                            body.toString(),
                            null
                    );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Could not change password. HTTP status: "
                                + response.statusCode()
                                + ". Supabase response: "
                                + response.body());
            }
            System.out.println("Supabase password update succeeded. HTTP status: " + response.statusCode());

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not connect to Supabase.",
                    exception);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Password change was interrupted.",
                    exception);
        }
    }
}