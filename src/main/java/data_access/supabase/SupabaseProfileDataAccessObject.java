package data_access.supabase;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Objects;

import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Handles profile persistence through Supabase.
 */
public final class SupabaseProfileDataAccessObject {
    private final SupabaseHttpClient httpClient;
    private final SupabaseAuthDataAccessObject authDataAccessObject;

    public SupabaseProfileDataAccessObject(SupabaseHttpClient httpClient) {
        this(httpClient, null);
    }

    public SupabaseProfileDataAccessObject(SupabaseHttpClient httpClient, SupabaseAuthDataAccessObject authDataAccessObject) {
        this.httpClient = Objects.requireNonNull(httpClient);
        this.authDataAccessObject = authDataAccessObject;
    }

    /**
     * Checks whether a username is already registered.
     */
    public boolean usernameExists(String username) throws IOException, InterruptedException {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }

        final JSONObject body = new JSONObject().put("p_username", username.trim());
        final HttpResponse<String> response = httpClient.request(
                "POST",
                "rest/v1/rpc/get_login_email",
                null,
                body.toString(),
                null
        );
        checkResponse(response, "check username availability");
        final Object result = new JSONTokener(response.body()).nextValue();
        return result instanceof String && !((String) result).trim().isEmpty();
    }

    /**
     * Creates a profile for a newly registered user.
     */
    public void createProfile(SupabaseSession session) throws IOException, InterruptedException {
        Objects.requireNonNull(session);
        final JSONObject body = new JSONObject()
                .put("id", session.getUserId())
                .put("username", session.getUsername());
        final HttpResponse<String> response = httpClient.request(
                "POST",
                "rest/v1/profiles",
                session.getAccessToken(),
                body.toString(),
                "return=minimal"
        );
        checkResponse(response, "create user profile");
    }

    /**
     * Updates the username in the user's Supabase profile.
     */
    public void updateUsername(SupabaseSession session, String newUsername) throws IOException, InterruptedException {
        Objects.requireNonNull(session);
        if (authDataAccessObject == null) {
            throw new IllegalStateException(
                    "Username updates require the authentication data access object.");
        }

        if (newUsername == null || newUsername.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty.");
        }

        final String trimmedUsername = newUsername.trim();

        if (trimmedUsername.length() > 100) {
            throw new IllegalArgumentException(
                    "Username is too long.");
        }

        final SupabaseSession currentSession =
                authDataAccessObject.getCurrentSession();

        if (currentSession == null
                || !currentSession.getUserId().equals(session.getUserId())) {
            throw new IllegalStateException(
                    "You must be logged in to change your username.");
        }

        final JSONObject body = new JSONObject()
                .put("username", trimmedUsername);

        final String path = "rest/v1/profiles?id=eq."
                + session.getUserId();

        final HttpResponse<String> response = httpClient.request("PATCH", path, session.getAccessToken(), body.toString(), "return=minimal");
        checkResponse(response, "update username");
        authDataAccessObject.updateCurrentUsername(trimmedUsername);
    }

    private void checkResponse(HttpResponse<String> response, String operation) {
        if (response.statusCode() < 200
                || response.statusCode() >= 300) {
            throw new IllegalStateException("Could not " + operation
                            + ". HTTP status: " + response.statusCode()
                            + ". Supabase details: " + response.body()
            );
        }
    }
}