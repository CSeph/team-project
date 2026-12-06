package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.stream.Stream;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Verifies the lifetime information shared by existing Auth and movie persistence adapters.
 *
 * <ul>
 *   <li>Input: synthetic Auth responses from a loopback server and immutable session values.
 *   <li>Action: registers a fixture account through the real authentication response parser.
 *   <li>Output: assertions prove that unknown or expired lifetimes cannot become future expiry.
 * </ul>
 *
 * <p>SOLID: DIP isolates the Auth endpoint. Pattern: integration fixture around an Adapter.
 */
class SupabaseSessionExpiryTest {
  private static final String USER_ID = "907e98fe-3ff1-4af7-80d7-ec32e05b5ca8";
  private HttpServer server;
  private SupabaseAuthDataAccessObject auth;
  private JSONObject reply;

  /** Supplies only synthetic account/session responses through a local HTTP endpoint. */
  @BeforeEach
  void prepareLoopbackAuth() throws IOException {
    reply =
        new JSONObject()
            .put("user", new JSONObject().put("id", USER_ID))
            .put("access_token", "fixture-access")
            .put("refresh_token", "fixture-refresh");
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/auth/v1/signup",
        exchange -> {
          exchange.getRequestBody().readAllBytes();
          final byte[] body = reply.toString().getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.start();
    auth =
        new SupabaseAuthDataAccessObject(
            new SupabaseHttpClient(
                "http://127.0.0.1:" + server.getAddress().getPort(),
                "sb_publishable_expiry-fixture"));
  }

  /** Releases the loopback endpoint without creating or changing hosted accounts. */
  @AfterEach
  void stopLoopbackAuth() {
    server.stop(0);
  }

  /**
   * Covers legacy callers that provide identity and credentials but omit their lifetime.
   *
   * <ul>
   *   <li>Input: the original four-argument session constructor.
   *   <li>Action: creates a session without a server-reported expiration.
   *   <li>Output: the session is marked expired rather than granted an invented lifetime.
   * </ul>
   */
  @Test
  void legacySessionWithoutExpiryFailsClosed() {
    final SupabaseSession session =
        new SupabaseSession(USER_ID, "Alice", "fixture-access", "fixture-refresh");
    assertEquals(Instant.EPOCH, session.getExpiresAt());
    assertFalse(session.getExpiresAt().isAfter(Instant.now()));
  }

  /**
   * Covers a renamed account retaining the exact same credentials and token expiration.
   *
   * <ul>
   *   <li>Input: an immutable session with a supplied expiration and replacement display name.
   *   <li>Action: invokes the existing withUsername operation.
   *   <li>Output: only the copied username changes; expiry and original identity remain intact.
   * </ul>
   */
  @Test
  void usernameCopyPreservesTheCapturedCredentialLifetime() {
    final Instant expiry = Instant.parse("2030-01-01T12:00:00Z");
    final SupabaseSession original =
        new SupabaseSession(USER_ID, "Alice", "fixture-access", "fixture-refresh", expiry);
    final SupabaseSession renamed = original.withUsername("Renamed Alice");
    assertNotSame(original, renamed);
    assertEquals("Alice", original.getUsername());
    assertEquals("Renamed Alice", renamed.getUsername());
    assertEquals(original.getUserId(), renamed.getUserId());
    assertEquals(original.getAccessToken(), renamed.getAccessToken());
    assertEquals(original.getRefreshToken(), renamed.getRefreshToken());
    assertEquals(expiry, renamed.getExpiresAt());
  }

  /**
   * Covers native Auth returning both absolute and relative expiration fields.
   *
   * <ul>
   *   <li>Input: a successful Auth response with a past expires_at and long expires_in value.
   *   <li>Action: parses the response through the existing signup adapter.
   *   <li>Output: the absolute expiration wins, so the expired token remains expired.
   * </ul>
   */
  @Test
  void absoluteServerExpirationWinsEvenWhenItIsAlreadyPast() throws Exception {
    reply.put("expires_at", 123456L).put("expires_in", 3600L);
    final SupabaseSession session = auth.signUp("Alice", "fixture-password");
    assertEquals(Instant.ofEpochSecond(123456L), session.getExpiresAt());
    assertEquals(session.getExpiresAt(), auth.getCurrentSession().getExpiresAt());
  }

  /**
   * Covers Auth responses that provide only remaining token lifetime.
   *
   * <ul>
   *   <li>Input: an expires_in value without an absolute expiration.
   *   <li>Action: records bounds immediately around the real response-parsing operation.
   *   <li>Output: the session expires within those bounds without requiring timed sleeps.
   * </ul>
   */
  @Test
  void remainingSecondsFallbackUsesTheResponseReceptionTime() throws Exception {
    reply.put("expires_in", 3600L);
    final Instant earliest = Instant.now().plusSeconds(3600);
    final SupabaseSession session = auth.signUp("Alice", "fixture-password");
    final Instant latest = Instant.now().plusSeconds(3600);
    assertFalse(session.getExpiresAt().isBefore(earliest));
    assertFalse(session.getExpiresAt().isAfter(latest));
  }

  /**
   * Covers absent, malformed, fractional, negative, and out-of-range token lifetime fields.
   *
   * <ul>
   *   <li>Input: Auth responses whose expiration data cannot safely describe a token lifetime.
   *   <li>Action: parses the response without inventing a default validity period.
   *   <li>Output: a closed expiration marker prevents movie persistence from trusting the token.
   * </ul>
   *
   * @param expirationFields synthetic native Auth lifetime fields
   */
  @ParameterizedTest
  @MethodSource("invalidExpirations")
  void missingOrInvalidLifetimeCannotCreateAnActiveMovieSession(JSONObject expirationFields)
      throws Exception {
    for (String key : expirationFields.keySet()) {
      reply.put(key, expirationFields.get(key));
    }
    assertEquals(Instant.EPOCH, auth.signUp("Alice", "fixture-password").getExpiresAt());
  }

  /**
   * Covers unusable absolute values when the documented relative fallback remains valid.
   *
   * <ul>
   *   <li>Input: an invalid expires_at and a positive integer expires_in.
   *   <li>Action: parses the successful response through Auth.
   *   <li>Output: only the valid relative lifetime contributes to the resulting expiration.
   * </ul>
   */
  @Test
  void invalidAbsoluteValueCanUsePositiveRelativeSeconds() throws Exception {
    reply.put("expires_at", "not-an-epoch").put("expires_in", 60L);
    final Instant earliest = Instant.now().plusSeconds(60);
    final SupabaseSession session = auth.signUp("Alice", "fixture-password");
    assertTrue(!session.getExpiresAt().isBefore(earliest));
    assertTrue(session.getExpiresAt().isBefore(Instant.now().plusSeconds(61)));
  }

  private static Stream<Arguments> invalidExpirations() {
    return Stream.of(
            new JSONObject(),
            new JSONObject().put("expires_at", JSONObject.NULL),
            new JSONObject().put("expires_in", JSONObject.NULL),
            new JSONObject().put("expires_at", -1L),
            new JSONObject().put("expires_in", 0L),
            new JSONObject().put("expires_in", -60L),
            new JSONObject().put("expires_in", "3600"),
            new JSONObject().put("expires_in", true),
            new JSONObject().put("expires_in", 1.5),
            new JSONObject().put("expires_at", Long.MAX_VALUE),
            new JSONObject().put("expires_in", Long.MAX_VALUE))
        .map(Arguments::of);
  }
}
