package data_access.supabase;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Handles signup, login, and logout through Supabase Auth.
 */
public final class SupabaseAuthDataAccessObject {
    public static final String INCORRECT_CREDENTIALS = "Incorrect username or password.";
    private static final int HTTP_BAD_REQUEST = 400;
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

        // Look up the account's original internal email using its current username.
        final String email = findInternalEmail(username.trim());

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
        // Supabase answers a wrong password with HTTP 400 and its own wording
        // ("Invalid login credentials"); show the app's message instead.
        if (response.statusCode() == HTTP_BAD_REQUEST) {
            throw new IllegalStateException(INCORRECT_CREDENTIALS);
        }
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
        final SupabaseSession session = currentSession;
        return session == null
                ? null
                : session.getUsername();
    }

    /**
     * Returns the current user's Supabase UUID.
     *
     * @return the UUID, or null if nobody is logged in
     */
    public String getCurrentUserId() {
        final SupabaseSession session = currentSession;
        return session == null
                ? null
                : session.getUserId();
    }

    /**
     * Converts a username into a stable internal email identifier.
     *
     * @param username the user's username
     * @return the generated email identifier
     */
    private String generateInternalEmail(String username) {
        return "u-" + UUID.randomUUID()
                + "@users.triggerwarning.app";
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
                    refreshToken,
                    sessionExpiry(response)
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
     * Reads the access-token lifetime in Supabase Auth's documented response fields.
     * <ul>
     *   <li>Input: signup or login supplies its successful authentication JSON response.</li>
     *   <li>Action: prefers epoch seconds, falling back to positive remaining seconds.</li>
     *   <li>Output: sessions carry real expiry or an expired marker for missing data.</li>
     * </ul>
     *
     * <p>SOLID: SRP keeps provider JSON interpretation in this adapter. Pattern: Adapter.</p>
     *
     * @param response successful Supabase authentication response
     * @return access-token expiration; invalid or absent lifetime data fails closed
     */
    private Instant sessionExpiry(JSONObject response) {
        try {
            final long absolute = positiveSeconds(response.opt("expires_at"));
            if (absolute > 0) {
                return Instant.ofEpochSecond(absolute);
            }
            final long remaining = positiveSeconds(response.opt("expires_in"));
            return remaining > 0 ? Instant.now().plusSeconds(remaining) : Instant.EPOCH;
        } catch (DateTimeException | ArithmeticException exception) {
            return Instant.EPOCH;
        }
    }

    /** Converts an exact positive JSON number to seconds without accepting text or fractions. */
    private long positiveSeconds(Object value) {
        if (!(value instanceof Number)) {
            return 0;
        }
        try {
            final long seconds = new BigDecimal(value.toString()).longValueExact();
            return Math.max(seconds, 0);
        } catch (NumberFormatException | ArithmeticException exception) {
            return 0;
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

    //Helper function
    private String findInternalEmail(String username)
            throws IOException, InterruptedException {

        final JSONObject body = new JSONObject()
                .put("p_username", username);

        final HttpResponse<String> response = httpClient.request(
                "POST",
                "rest/v1/rpc/get_login_email",
                null,
                body.toString(),
                null
        );

        checkResponse(response);

        try {
            final Object result =
                    new org.json.JSONTokener(response.body()).nextValue();

            if (!(result instanceof String)
                    || ((String) result).trim().isEmpty()) {
                throw new IllegalStateException(INCORRECT_CREDENTIALS);
            }

            return (String) result;
        }
        catch (JSONException exception) {
            throw new IllegalStateException(
                    "Could not look up the account. Please try again.",
                    exception
            );
        }
    }

    public void updateCurrentUsername(String newUsername) {
        if (currentSession == null) {
            throw new IllegalStateException(
                    "No user is currently logged in."
            );
        }
        currentSession = currentSession.withUsername(newUsername);
    }

    /**
     * Checks whether the supplied password is the current user's password.
     * This does not replace or modify the current session.
     *
     * @param password the password to check
     * @return true if it is the current password, false otherwise
     */
    public boolean isCurrentPassword(String password) {

        if (currentSession == null) {
            throw new IllegalStateException(
                    "You must be logged in to check your password.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty.");
        }

        try {
            // Look up the user's internal Supabase email.
            final String email =
                    findInternalEmail(currentSession.getUsername());

            final JSONObject body = new JSONObject()
                    .put("email", email)
                    .put("password", password);

            // Authenticate separately without changing currentSession.
            final HttpResponse<String> response = httpClient.request(
                    "POST",
                    "auth/v1/token?grant_type=password",
                    null,
                    body.toString(),
                    null
            );

            if (response.statusCode() >= 200
                    && response.statusCode() < 300) {
                return true;
            }

            // Only treat an invalid-password response as a mismatch.
            final String responseBody = response.body();

            if (responseBody != null
                    && responseBody.toLowerCase().contains(
                    "invalid login credentials")) {
                return false;
            }

            throw new IllegalStateException(
                    "Could not verify the password. HTTP status: "
                            + response.statusCode());

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not connect to Supabase while checking the password.",
                    exception);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Password verification was interrupted.",
                    exception);
        }
    }
}
