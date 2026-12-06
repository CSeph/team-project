package support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.account.SupabaseSavedMoviesDataAccessObject;
import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseHttpClient;
import data_access.supabase.SupabaseSession;
import interface_adapter.movie_api.MovieSessionSource.Session;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Supplies real Auth/storage adapters with isolated loopback HTTP endpoints and synthetic accounts.
 *
 * <ul>
 *   <li>Input: tests choose a username and immutable account UUID.
 *   <li>Action: a local HTTP contract retains owner-filtered rows across adapter instances.
 *   <li>Output: tests exercise persistence and session changes without real users or CSV files.
 * </ul>
 *
 * <p>This fixture models ownership and account deletion; it does not verify hosted RLS or SQL
 * cascading deletion. Those require database-policy tests. Pattern: test fixture around Adapters.
 */
public final class SavedMovieCloudFixture implements AutoCloseable {
  /** Synthetic stable identity for the first account. */
  public static final UUID ALICE = UUID.fromString("11111111-1111-4111-8111-111111111111");

  /** Synthetic stable identity for the second account. */
  public static final UUID BOB = UUID.fromString("22222222-2222-4222-8222-222222222222");

  private final HttpServer server;
  private final SupabaseHttpClient transport;
  private final SupabaseAuthDataAccessObject auth;
  private final Map<UUID, Map<String, JSONObject>> rows = new ConcurrentHashMap<>();
  private final AtomicInteger requests = new AtomicInteger();
  private volatile UUID signingIn;
  private volatile Instant expiration = Instant.now().plusSeconds(3600);
  private volatile int failureStatus;

  /**
   * Creates only loopback endpoints; no account files or hosted credentials are consulted.
   *
   * @throws IOException if the local test server cannot bind its port
   */
  public SavedMovieCloudFixture() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", this::handle);
    server.start();
    transport =
        new SupabaseHttpClient(
            HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build(),
            URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
            "sb_publishable_saved_movie_fixture",
            Duration.ofSeconds(5));
    auth = new SupabaseAuthDataAccessObject(transport);
  }

  /**
   * Returns the real authentication adapter used by the isolated project contract.
   *
   * @return authentication adapter connected to the loopback service
   */
  public SupabaseAuthDataAccessObject auth() {
    return auth;
  }

  /**
   * Issues a synthetic Auth response for the requested immutable account identity.
   *
   * @param userId immutable synthetic account identity
   * @param username name exposed by the application session
   */
  public void signIn(UUID userId, String username) {
    signingIn = userId;
    rows.computeIfAbsent(userId, ignored -> new LinkedHashMap<>());
    try {
      auth.signUp(username, "fixture-password");
    } catch (IOException | InterruptedException exception) {
      if (exception instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new AssertionError("The loopback authentication fixture failed.", exception);
    }
  }

  /** Clears the application's Auth session through its actual logout operation. */
  public void signOut() {
    try {
      auth.logout();
    } catch (IOException | InterruptedException exception) {
      if (exception instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw new AssertionError("The loopback logout fixture failed.", exception);
    }
  }

  /**
   * Supplies the existing saved-movie implementation with the same UUID/token/expiry snapshot.
   *
   * @return a new adapter sharing the fixture's current session and persistent backend rows
   */
  public SupabaseSavedMoviesDataAccessObject store() {
    return new SupabaseSavedMoviesDataAccessObject(
        transport,
        auth::getCurrentUsername,
        () -> {
          final SupabaseSession active = auth.getCurrentSession();
          return active == null
              ? null
              : new Session(
                  active.getUsername(),
                  UUID.fromString(active.getUserId()),
                  active.getAccessToken(),
                  active.getExpiresAt());
        });
  }

  /**
   * Models the database's account-cascade contract without claiming to execute SQL.
   *
   * @param owner account identity whose simulated backend records are removed
   */
  public void deleteAccount(UUID owner) {
    rows.remove(owner);
  }

  /**
   * Returns an independent view of committed row identities for fixture assertions.
   *
   * @param owner account identity inspected without changing the application session
   * @return independent list of that owner's committed movie IDs
   */
  public List<String> savedIds(UUID owner) {
    final Map<String, JSONObject> values = rows.get(owner);
    return values == null ? List.of() : new ArrayList<>(values.keySet());
  }

  /**
   * Makes subsequent storage requests fail before changing fixture rows; zero restores success.
   *
   * @param status simulated HTTP failure status, or zero to resume successful requests
   */
  public void failStorageWith(int status) {
    failureStatus = status;
  }

  /** Sets the lifetime supplied by the next synthetic Auth response. */
  public void expireNextSession() {
    expiration = Instant.now().minusSeconds(60);
  }

  /**
   * Counts storage requests so rejected sessions can be shown to fail before network access.
   *
   * @return number of saved-movie HTTP requests received by the fixture
   */
  public int storageRequests() {
    return requests.get();
  }

  /** Stops the loopback server and discards only synthetic test data. */
  @Override
  public void close() {
    server.stop(0);
  }

  private void handle(HttpExchange exchange) throws IOException {
    final String path = exchange.getRequestURI().getPath();
    final String body =
        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    if ("/auth/v1/signup".equals(path)) {
      respond(
          exchange,
          200,
          new JSONObject()
              .put("access_token", "fixture-" + signingIn)
              .put("refresh_token", "refresh-" + signingIn)
              .put("expires_at", expiration.getEpochSecond())
              .put("user", new JSONObject().put("id", signingIn.toString()))
              .toString());
      return;
    }
    if ("/auth/v1/logout".equals(path)) {
      respond(exchange, 204, "");
      return;
    }
    if (!"/rest/v1/movie_saved_items".equals(path)) {
      respond(exchange, 404, "{}");
      return;
    }
    requests.incrementAndGet();
    if (failureStatus != 0) {
      respond(exchange, failureStatus, "{\"message\":\"fixture storage unavailable\"}");
      return;
    }
    final String authorization = exchange.getRequestHeaders().getFirst("Authorization");
    final UUID owner;
    try {
      owner = UUID.fromString(authorization.substring("Bearer fixture-".length()));
    } catch (RuntimeException exception) {
      respond(exchange, 401, "{}");
      return;
    }
    final Map<String, JSONObject> collection = rows.get(owner);
    if (collection == null) {
      respond(exchange, 401, "{}");
      return;
    }
    final Map<String, String> query = query(exchange.getRequestURI());
    if ("POST".equals(exchange.getRequestMethod())) {
      final JSONObject row = new JSONObject(body);
      if (!owner.toString().equals(row.getString("user_id"))) {
        respond(exchange, 403, "{}");
        return;
      }
      collection.put(row.get("movie_id").toString(), row);
      respond(exchange, 201, "");
    } else if (!owner.toString().equals(query.getOrDefault("user_id", "").replace("eq.", ""))) {
      respond(exchange, 403, "{}");
    } else if ("GET".equals(exchange.getRequestMethod())) {
      respond(exchange, 200, new JSONArray(collection.values()).toString());
    } else if ("DELETE".equals(exchange.getRequestMethod())) {
      collection.remove(query.get("movie_id").substring("eq.".length()));
      respond(exchange, 204, "");
    } else {
      respond(exchange, 405, "{}");
    }
  }

  private static Map<String, String> query(URI uri) {
    final Map<String, String> result = new LinkedHashMap<>();
    if (uri.getRawQuery() != null) {
      for (String part : uri.getRawQuery().split("&")) {
        final String[] value = part.split("=", 2);
        result.put(
            URLDecoder.decode(value[0], StandardCharsets.UTF_8),
            value.length == 2 ? URLDecoder.decode(value[1], StandardCharsets.UTF_8) : "");
      }
    }
    return result;
  }

  private static void respond(HttpExchange exchange, int status, String text) throws IOException {
    final byte[] body = text.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
    if (body.length > 0) {
      exchange.getResponseBody().write(body);
    }
    exchange.close();
  }
}
