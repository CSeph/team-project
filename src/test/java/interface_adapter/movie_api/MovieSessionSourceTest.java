package interface_adapter.movie_api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.movie_api.MovieSessionSource.Session;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit scenarios for the future login feature's immutable, credential-redacting session boundary.
 */
@Tag("unit")
class MovieSessionSourceTest {
  /**
   * Verifies that a login result retains its account, identity, credential, and expiration
   * together.
   *
   * <ul>
   *   <li>Input: one authenticated identity and a fixed expiration instant.
   *   <li>Action: the future login source supplies its immutable snapshot.
   *   <li>Output: all fields retain their original values without a replacement login.
   * </ul>
   */
  @Test
  void sessionSnapshotKeepsTheAuthenticatedOwnerAndCredentialTogether() {
    final UUID owner = UUID.fromString("11111111-1111-4111-8111-111111111111");
    final Instant expiry = Instant.parse("2030-01-01T00:00:00Z");
    final Session value = new Session("Alice", owner, "alice-test-token", expiry);
    final MovieSessionSource source = () -> value;
    assertEquals("Alice", source.currentSession().getUsername());
    assertEquals(owner, value.getUserId());
    assertEquals("alice-test-token", value.getAccessToken());
    assertEquals(expiry, value.getExpiresAt());
  }

  /**
   * Verifies that diagnostic text does not disclose a supplied bearer credential.
   *
   * <ul>
   *   <li>Input: a snapshot containing one synthetic credential.
   *   <li>Action: application diagnostics request its string representation.
   *   <li>Output: a fixed redaction marker replaces the token text.
   * </ul>
   *
   * @param token synthetic bearer credential supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {"alice-test-token", "synthetic.header.signature", "private-test-credential"})
  void diagnosticTextAlwaysRedactsTheAccessToken(String token) {
    final Session value = new Session("Alice", UUID.randomUUID(), token, Instant.EPOCH);
    assertFalse(value.toString().contains(token));
    assertTrue(value.toString().contains("accessToken=[redacted]"));
  }

  /**
   * Verifies that absent authentication is transported without fabricating account information.
   *
   * <ul>
   *   <li>Input: a signed-out source and an incomplete result from a future login integration.
   *   <li>Action: callers inspect those raw boundary values.
   *   <li>Output: absent fields remain absent for the backend adapter to reject before HTTP.
   * </ul>
   */
  @Test
  void missingAuthenticationDoesNotCreateSyntheticUsersOrTokens() {
    final MovieSessionSource source = () -> null;
    assertNull(source.currentSession());
    final Session incomplete = new Session(null, null, null, null);
    assertNull(incomplete.getUsername());
    assertNull(incomplete.getUserId());
    assertNull(incomplete.getAccessToken());
    assertNull(incomplete.getExpiresAt());
    assertTrue(incomplete.toString().contains("accessToken=[redacted]"));
  }
}
