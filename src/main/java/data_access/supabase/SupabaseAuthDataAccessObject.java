package data_access.supabase;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Handles signup, login, and logout through Supabase Auth.
 */
public final class SupabaseAuthDataAccessObject {

    private final SupabaseHttpClient httpClient;
    private volatile SupabaseSession currentSession;

    /**
     * Creates the authentication data access object.
     *
     * @param httpClient the configured Supabase HTTP client
     */
    public SupabaseAuthDataAccessObject(SupabaseHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(httpClient);
    }

    /**
     * Registers a new user using a generated internal email address.
     *
     * @param username the desired username
     * @param password the user's password
     * @return the authenticated user's session
     * @throws IOException if the HTTP request fails
     * @throws InterruptedException if the request is interrupted
     */
    public SupabaseSession signUp(String username, String password)
            throws IOException, InterruptedException {

        validateCredentials(username, password);

        final String email = generateInternalEmail(username);

        final JSONObject body = new JSONObject()
                .put("email", email)
                .put("password", password);

        final HttpResponse<String> response = httpClient.request(
                "POST",
                "auth/v1/signup",
                null,
                body.toString(),
                null
        );

        checkResponse(response);

        final SupabaseSession session =
                createSession(response.body(), username);

        this.currentSession = session;
        return session;
    }

    /**
     * Authenticates an existing user through Supabase Auth.
     *
     * @param username the user's username
     * @param password the user's password
     * @return the authenticated user's session
     * @throws IOException if the HTTP request fails
     * @throws InterruptedException if the request is interrupted
     */
    public SupabaseSession login(String username, String password)
            throws IOException, InterruptedException {

        validateCredentials(username, password);

        final String email = generateInternalEmail(username);

        final JSONObject body = new JSONObject()
                .put("email", email)
                .put("password", password);

        final HttpResponse<String> response = httpClient.request(
                "POST",
                "auth/v1/token?grant_type=password",
                null,
                body.toString(),
                null
        );

        checkResponse(response);

        final SupabaseSession session =
                createSession(response.body(), username);

        this.currentSession = session;
        return session;
    }

    /**
     * Logs out the current user and clears the local session.
     *
     * @throws IOException if the HTTP request fails
     * @throws InterruptedException if the request is interrupted
     */
    public void logout() throws IOException, InterruptedException {

        if (currentSession == null) {
            return;
        }

        try {
            final HttpResponse<String> response = httpClient.request(
                    "POST",
                    "auth/v1/logout",
                    currentSession.getAccessToken(),
                    null,
                    null
            );

            checkResponse(response);
        }
        finally {
            currentSession = null;
        }
    }

    /**
     * Returns the currently authenticated session.
     *
     * @return the current session, or null if nobody is logged in
     */
    public SupabaseSession getCurrentSession() {
        return currentSession;
    }

    /**
     * Returns the current user's username.
     *
     * @return the username, or null if nobody is logged in
     */
    public String getCurrentUsername() {
        return currentSession == null
                ? null
                : currentSession.getUsername();
    }

    /**
     * Returns the current user's Supabase UUID.
     *
     * @return the UUID, or null if nobody is logged in
     */
    public String getCurrentUserId() {
        return currentSession == null
                ? null
                : currentSession.getUserId();
    }

    /**
     * Converts a username into a stable internal email identifier.
     *
     * @param username the user's username
     * @return the generated email identifier
     */
    private String generateInternalEmail(String username) {

        final String normalizedUsername =
                username.trim().toLowerCase(Locale.ROOT);

        final String encodedUsername = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        normalizedUsername.getBytes(StandardCharsets.UTF_8)
                );

        return "u-" + encodedUsername + "@users.triggerwarning.app";
    }

    /**
     * Validates the supplied credentials.
     *
     * @param username the username
     * @param password the password
     */
    private void validateCredentials(String username, String password) {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        if (username.trim().length() > 100) {
            throw new IllegalArgumentException("Username is too long.");
        }
    }

    /**
     * Converts a successful authentication response into a session.
     *
     * @param responseBody the JSON response from Supabase
     * @param username the username supplied by the application
     * @return the authenticated session
     */
    private SupabaseSession createSession(
            String responseBody,
            String username) {

        try {
            final JSONObject response = new JSONObject(responseBody);

            final JSONObject user = response.getJSONObject("user");

            final String userId = user.getString("id");
            final String accessToken = response.getString("access_token");
            final String refreshToken = response.getString("refresh_token");

            return new SupabaseSession(
                    userId,
                    username.trim(),
                    accessToken,
                    refreshToken
            );
        }
        catch (JSONException exception) {
            throw new IllegalStateException(
                    "Supabase did not return an authentication session. "
                            + "Check whether email confirmation is disabled.",
                    exception
            );
        }
    }

    /**
     * Checks whether Supabase returned a successful HTTP response.
     *
     * @param response the HTTP response
     */
    private void checkResponse(HttpResponse<String> response) {

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            String message = "Supabase authentication request failed.";

            try {
                final JSONObject error =
                        new JSONObject(response.body());

                message = error.optString(
                        "msg",
                        error.optString(
                                "message",
                                error.optString("error_description", message)
                        )
                );
            }
            catch (JSONException exception) {
                // Keep the default error message.
            }

            throw new IllegalStateException(message);
        }
    }
}