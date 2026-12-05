package data_access.supabase;

import java.time.Instant;
import java.util.Objects;

/**
 * Carries one account's identity, credentials, and token expiration.
 * <ul>
 *   <li>Input: Supabase Auth supplies the session fields after signup or login.</li>
 *   <li>Action: retains one consistent snapshot without retaining the user's password.</li>
 *   <li>Output: account and movie adapters receive the same owner and credential lifetime.</li>
 * </ul>
 *
 * <p>SOLID: SRP limits this object to session state. Pattern: Value Object.</p>
 */
public class SupabaseSession {

    private final String userId;
    private final String username;
    private final String accessToken;
    private final String refreshToken;
    private final Instant expiresAt;

    /**
     * Preserves existing callers that do not supply an authentication lifetime.
     * <ul>
     *   <li>Input: an older caller supplies identity and credentials without an expiry.</li>
     *   <li>Action: delegates with an expired marker instead of inventing token validity.</li>
     *   <li>Output: new movie persistence checks require a server-reported lifetime.</li>
     * </ul>
     *
     * @param userId authenticated Supabase UUID
     * @param username application account name
     * @param accessToken private bearer token
     * @param refreshToken private renewal token
     */
    public SupabaseSession(
            String userId,
            String username,
            String accessToken,
            String refreshToken) {

        this(userId, username, accessToken, refreshToken, Instant.EPOCH);
    }

    /**
     * Captures the token lifetime returned by Supabase Auth.
     * <ul>
     *   <li>Input: the authentication adapter supplies identity, tokens, and their expiry.</li>
     *   <li>Action: retains those values together without inventing a credential lifetime.</li>
     *   <li>Output: movie persistence can reject an expired authentication snapshot.</li>
     * </ul>
     *
     * <p>SOLID: SRP limits this value object to session data. Pattern: Immutable Value Object.</p>
     *
     * @param userId authenticated Supabase UUID
     * @param username application account name
     * @param accessToken private bearer token
     * @param refreshToken private renewal token
     * @param expiresAt server-reported access-token expiration
     */
    public SupabaseSession(
            String userId,
            String username,
            String accessToken,
            String refreshToken,
            Instant expiresAt) {

        this.userId = userId;
        this.username = username;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = Objects.requireNonNull(expiresAt);
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    /**
     * Supplies the captured credential expiration to authenticated movie adapters.
     * <ul>
     *   <li>Input: movie composition requests the authentication snapshot's lifetime.</li>
     *   <li>Action: returns the immutable expiration instant.</li>
     *   <li>Output: the persistence boundary can stop expired credentials before HTTP.</li>
     * </ul>
     *
     * <p>SOLID: ISP supplies only the lifetime needed by consumers. Pattern: Value Object.</p>
     *
     * @return token expiration, or the epoch for legacy sessions without a supplied lifetime
     */
    public Instant getExpiresAt() {
        return expiresAt;
    }

    /**
     * Copies the session after a profile rename without extending its credential lifetime.
     * <ul>
     *   <li>Input: account settings supplies the newly persisted username.</li>
     *   <li>Action: creates a new value while preserving owner, tokens, and expiration.</li>
     *   <li>Output: movie requests use the new name with the original token lifetime.</li>
     * </ul>
     *
     * @param newUsername newly persisted application account name
     * @return renamed snapshot with unchanged credentials and expiration
     */
    public SupabaseSession withUsername(String newUsername) {
        return new SupabaseSession(userId, newUsername, accessToken, refreshToken, expiresAt);
    }
}
