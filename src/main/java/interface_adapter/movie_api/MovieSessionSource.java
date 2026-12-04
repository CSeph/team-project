package interface_adapter.movie_api;

import java.time.Instant;
import java.util.UUID;

/**
 * Supplies an authenticated session when the team's future Supabase login is connected.
 *
 * <ul>
 *   <li>Input: the existing account feature supplies its authenticated session snapshot.
 *   <li>Action: exposes credentials without creating accounts or substituting local CSV login.
 *   <li>Output: a backend adapter validates the snapshot before accessing account-owned data.
 * </ul>
 *
 * <p>SOLID: ISP exposes only the session information needed by movie persistence. Pattern: Adapter
 * boundary; Session is an immutable value object. Implementations return null when signed out.
 */
@FunctionalInterface
public interface MovieSessionSource {
  /**
   * Captures the authenticated account currently supplied by the login feature.
   *
   * <ul>
   *   <li>Input: the backend adapter requests authentication context for one operation.
   *   <li>Action: obtains one snapshot without performing a replacement login.
   *   <li>Output: the adapter receives the session, or null when no session is available.
   * </ul>
   *
   * @return the current immutable session, or null
   */
  Session currentSession();

  /**
   * Carries one login result without exposing the access token through diagnostic text.
   *
   * <ul>
   *   <li>Input: the authentication feature supplies identity, token, and token expiration.
   *   <li>Action: retains immutable values; consumers validate them before each operation.
   *   <li>Output: backend adapters receive a consistent account/token pair during session changes.
   * </ul>
   *
   * <p>SOLID: SRP limits the value to transporting authentication context. Pattern: Immutable value
   * object; this class does not authenticate, refresh tokens, or create users.
   */
  final class Session {
    private final String username;
    private final UUID userId;
    private final String accessToken;
    private final Instant expiresAt;

    /**
     * Captures the supplied authentication fields without replacing missing values.
     *
     * <ul>
     *   <li>Input: the login feature supplies values from its Supabase authentication response.
     *   <li>Action: stores the fields unchanged for validation by the consuming adapter.
     *   <li>Output: the caller receives a snapshot that cannot switch owners during a request.
     * </ul>
     *
     * @param username existing application username associated with this authentication result
     * @param userId stable Supabase authentication UUID
     * @param accessToken bearer access token; never include it in application diagnostics
     * @param expiresAt instant at which this token is no longer usable
     */
    public Session(String username, UUID userId, String accessToken, Instant expiresAt) {
      this.username = username;
      this.userId = userId;
      this.accessToken = accessToken;
      this.expiresAt = expiresAt;
    }

    /**
     * Returns the captured application username.
     *
     * <ul>
     *   <li>Input: the adapter requests the account name from this snapshot.
     *   <li>Action: reads its immutable username.
     *   <li>Output: the adapter can compare it with the submitted and active account names.
     * </ul>
     *
     * @return captured username, which the consumer must validate
     */
    public String getUsername() {
      return username;
    }

    /**
     * Returns the stable authenticated owner used by row-level security.
     *
     * <ul>
     *   <li>Input: the adapter requests the authenticated identity.
     *   <li>Action: reads the UUID captured with this token.
     *   <li>Output: the adapter supplies that identity in owner filters and saved rows.
     * </ul>
     *
     * @return captured Supabase authentication UUID
     */
    public UUID getUserId() {
      return userId;
    }

    /**
     * Returns the bearer token for an authenticated HTTP request.
     *
     * <ul>
     *   <li>Input: the adapter has validated the captured account and token expiration.
     *   <li>Action: reads the token paired with that owner.
     *   <li>Output: the HTTP client receives the value only for its Authorization header.
     * </ul>
     *
     * @return captured bearer access token
     */
    public String getAccessToken() {
      return accessToken;
    }

    /**
     * Returns the captured expiration of the bearer token.
     *
     * <ul>
     *   <li>Input: the adapter requests the snapshot's token lifetime.
     *   <li>Action: reads its immutable expiration instant.
     *   <li>Output: the adapter can reject an expired session before sending HTTP traffic.
     * </ul>
     *
     * @return captured token expiration
     */
    public Instant getExpiresAt() {
      return expiresAt;
    }

    /**
     * Describes account context while redacting its bearer credential.
     *
     * <ul>
     *   <li>Input: diagnostics request a representation of this session.
     *   <li>Action: includes identity and expiration but substitutes a fixed token marker.
     *   <li>Output: diagnostic text never includes the supplied access token.
     * </ul>
     *
     * @return session description with its credential redacted
     */
    @Override
    public String toString() {
      return "MovieSession{username="
          + username
          + ", userId="
          + userId
          + ", expiresAt="
          + expiresAt
          + ", accessToken=[redacted]}";
    }
  }
}
