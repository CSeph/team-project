
package data_access.supabase;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Objects;

import org.json.JSONObject;

/**
 * Handles profile persistence through Supabase.
 */
public final class SupabaseProfileDataAccessObject {

    private final SupabaseHttpClient httpClient;

    public SupabaseProfileDataAccessObject(
            SupabaseHttpClient httpClient) {
        this.httpClient = Objects.requireNonNull(httpClient);
    }

    /**
     * Creates a profile for a newly registered user.
     *
     * @param session the authenticated user's session
     * @throws IOException if the HTTP request fails
     * @throws InterruptedException if the request is interrupted
     */
    public void createProfile(SupabaseSession session)
            throws IOException, InterruptedException {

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

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            throw new IllegalStateException(
                    "Could not create user profile. HTTP status: "
                            + response.statusCode()
                            + ". Supabase details: "
                            + response.body()
            );
        }
    }
}