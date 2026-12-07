package data_access.supabase;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import org.json.JSONObject;

/**
 * Sends bounded, authenticated requests to one configured Supabase project.
 *
 * <ul>
 *   <li>Input: the existing data-access adapters supply paths, JSON bodies, and session tokens.
 *   <li>Action: validates destinations and headers before HTTP and bounds received response bytes.
 *   <li>Output: adapters receive the response or a sanitized validation/transport failure.
 * </ul>
 *
 * <p>SOLID: SRP keeps transport checks separate from account/movie rules. Pattern: Adapter.
 */
public final class SupabaseHttpClient {
  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
  private static final int MAX_RESPONSE_BYTES = 8 * 1024 * 1024;

  private final HttpClient httpClient;
  private final String baseUrl;
  private final String apiKey;
  private final Duration requestTimeout;

  /** Uses the application's existing public Supabase configuration. */
  public SupabaseHttpClient() {
    this(SupabaseConfig.SUPABASE_URL, SupabaseConfig.SUPABASE_KEY);
  }

  /**
   * Creates the shared project transport using public connection settings.
   *
   * @param baseUrl HTTPS project origin, or loopback HTTP for local tests
   * @param apiKey public publishable key or legacy anonymous key
   */
  public SupabaseHttpClient(String baseUrl, String apiKey) {
    this(
        HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build(),
        URI.create(validateBaseUrl(baseUrl)),
        apiKey,
        REQUEST_TIMEOUT);
  }

  /**
   * Supplies a project transport without changing the existing string-based configuration.
   *
   * <ul>
   *   <li>Input: composition supplies a nonredirecting HTTP client, project origin, and public key.
   *   <li>Action: delegates validation with the existing thirty-second request timeout.
   *   <li>Output: saved-movie adapters and isolated HTTP tests share this transport.
   * </ul>
   *
   * <p>SOLID: DIP permits injected transport. Pattern: Adapter construction.
   *
   * @param client HTTP client with redirects disabled
   * @param projectUrl the Supabase project origin
   * @param publishableKey public client key
   */
  public SupabaseHttpClient(HttpClient client, URI projectUrl, String publishableKey) {
    this(client, projectUrl, publishableKey, REQUEST_TIMEOUT);
  }

  /**
   * Supplies an explicit timeout while confining all requests to one project origin.
   *
   * <ul>
   *   <li>Input: composition or a test supplies transport, public settings, and a timeout.
   *   <li>Action: validates the origin and rejects redirects or nonpositive timeouts.
   *   <li>Output: existing request callers receive the configured bounded-wait transport.
   * </ul>
   *
   * <p>SOLID: SRP leaves account and movie rules with their adapters. Pattern: Adapter.
   *
   * @param client HTTP client with redirects disabled
   * @param projectUrl the Supabase project origin
   * @param publishableKey public client key
   * @param timeout positive timeout for each request
   */
  public SupabaseHttpClient(
      HttpClient client, URI projectUrl, String publishableKey, Duration timeout) {
    this.httpClient = Objects.requireNonNull(client);
    this.baseUrl = validateBaseUrl(Objects.requireNonNull(projectUrl).toString());
    this.apiKey = validateApiKey(publishableKey);
    this.requestTimeout = Objects.requireNonNull(timeout);
    if (client.followRedirects() != HttpClient.Redirect.NEVER
        || timeout.isZero()
        || timeout.isNegative()) {
      throw new IllegalArgumentException("Use a nonredirecting client and positive timeout.");
    }
  }

  /**
   * Sends a validated request without following redirects or buffering an unbounded response.
   *
   * <ul>
   *   <li>Input: an adapter supplies the method, relative path, optional token/body, and Prefer.
   *   <li>Action: rejects invalid credentials and header characters before constructing headers.
   *   <li>Output: the caller receives a response, IOException, or interruption for its failure
   *       view.
   * </ul>
   *
   * <p>SOLID: DIP preserves the adapters' existing transport entry point. Pattern: Adapter.
   *
   * @param method supported HTTP method
   * @param relativePath project-relative request path and allowed query
   * @param accessToken current user's token, or null/empty for public-key authorization
   * @param body optional JSON request body
   * @param prefer optional visible-ASCII response preference
   * @return response whose UTF-8 body is at most eight MiB
   * @throws IOException if the service cannot be reached or the response exceeds eight MiB
   * @throws InterruptedException if the caller cancels the request
   */
  public HttpResponse<String> request(
      String method, String relativePath, String accessToken, String body, String prefer)
      throws IOException, InterruptedException {

    validateMethod(method);
    validateRelativePath(relativePath);
    validateHeaderValue(accessToken, false);
    validateHeaderValue(prefer, true);
    if (accessToken != null && !accessToken.isEmpty()) {
      validateCredential(accessToken, "authenticated");
    }

    final String url = baseUrl + "/" + relativePath;

    final HttpRequest.Builder requestBuilder =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(requestTimeout)
            .header("apikey", apiKey)
            .header("Accept", "application/json");

    if (body != null) {
      requestBuilder.header("Content-Type", "application/json");
    }

    if (accessToken != null && !accessToken.isBlank()) {
      requestBuilder.header("Authorization", "Bearer " + accessToken);
    } else {
      requestBuilder.header("Authorization", "Bearer " + apiKey);
    }

    if (prefer != null && !prefer.isBlank()) {
      requestBuilder.header("Prefer", prefer);
    }

    final HttpRequest.BodyPublisher bodyPublisher =
        body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body);

    requestBuilder.method(method, bodyPublisher);

    return httpClient.send(
        requestBuilder.build(),
        responseInfo -> new BoundedResponseBodySubscriber(MAX_RESPONSE_BYTES));
  }

  private static String validateBaseUrl(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Supabase URL is not configured.");
    }

    final URI uri;
    try {
      uri = URI.create(value);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("Invalid Supabase URL.");
    }

    final String scheme = uri.getScheme();

    final boolean secure = "https".equalsIgnoreCase(scheme);

    final boolean local =
        "http".equalsIgnoreCase(scheme)
            && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()));

    if ((!secure && !local)
        || uri.getHost() == null
        || uri.getUserInfo() != null
        || uri.getPort() == 0
        || uri.getPort() > 65535
        || uri.getQuery() != null
        || uri.getFragment() != null
        || (uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath()))) {

      throw new IllegalArgumentException("Invalid Supabase URL.");
    }

    return value.replaceAll("/+$", "");
  }

  private static String validateApiKey(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Supabase API key is not configured.");
    }

    validateHeaderValue(value, false);
    validateCredential(value, "anon");
    return value;
  }

  /**
   * Rejects malformed header values before a JDK exception can include their contents.
   *
   * @param value optional header text from the calling adapter
   * @param allowSpaces whether ordinary spaces are allowed inside a Prefer value
   */
  private static void validateHeaderValue(String value, boolean allowSpaces) {
    if (value == null || value.isEmpty()) {
      return;
    }
    if (value.isBlank()) {
      throw new IllegalArgumentException("Invalid Supabase request header.");
    }
    final int minimum = allowSpaces ? 32 : 33;
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      if (character < minimum || character > 126) {
        throw new IllegalArgumentException("Invalid Supabase request header.");
      }
    }
  }

  /**
   * Screens known secret formats and legacy JWT roles without claiming to verify signatures.
   *
   * <ul>
   *   <li>Input: a public project key or a session token supplied by an existing adapter.
   *   <li>Action: rejects provider/admin secrets and unexpected roles in structured JWTs.
   *   <li>Output: accepted credentials reach HTTP; Supabase performs actual authentication.
   * </ul>
   *
   * @param value nonempty, validated visible-ASCII credential
   * @param expectedRole anon for a public key or authenticated for a user token
   */
  private static void validateCredential(String value, String expectedRole) {
    final String lower = value.toLowerCase(Locale.ROOT);
    if (lower.startsWith("sb_secret_")
        || lower.startsWith("ddd_")
        || lower.equals("service_role")
        || lower.startsWith("service_role_")
        || lower.equals("postgres")
        || lower.equals("supabase_admin")) {
      throw new IllegalArgumentException(
          "Use a public project key and an authenticated user token.");
    }
    final String[] segments = value.split("\\.", -1);
    if (segments.length != 3) {
      return;
    }
    try {
      final String payload =
          new String(Base64.getUrlDecoder().decode(segments[1]), StandardCharsets.UTF_8);
      final JSONObject claims = new JSONObject(payload);
      if (!expectedRole.equals(claims.optString("role"))) {
        throw new IllegalArgumentException("Unexpected Supabase credential role.");
      }
    } catch (RuntimeException exception) {
      throw new IllegalArgumentException(
          "Use a public project key and an authenticated user token.");
    }
  }

  private static void validateMethod(String method) {
    if (method == null || !method.matches("GET|POST|PUT|PATCH|DELETE|HEAD")) {
      throw new IllegalArgumentException("Unsupported HTTP method.");
    }
  }

  private static void validateRelativePath(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      throw new IllegalArgumentException("Request path is required.");
    }

    final String[] parts = relativePath.split("\\?", 2);

    final String path = parts[0];

    final String query = parts.length > 1 ? parts[1] : null;

    if (!path.matches("[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")) {

      throw new IllegalArgumentException("Invalid request path.");
    }

    final String uuidPattern =
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-" + "[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-" + "[0-9a-fA-F]{12}";

    final boolean validMovieQuery =
        query != null
            && (query.matches("action=search&query=[A-Za-z0-9%+._~-]+")
                || query.matches("action=details&id=[0-9]+")
                || query.matches("action=ratings&id=[0-9]+"));

    // These are the existing saved-movie adapter's owner-filtered read, upsert, and delete forms.
    final boolean validSavedMovieQuery =
        "rest/v1/movie_saved_items".equals(path)
            && query != null
            && (query.matches(
                    "select=user_id,movie_id,metadata,vote_average&user_id=eq\\."
                        + uuidPattern
                        + "&order=saved_at\\.asc,movie_id\\.asc&limit=501")
                || "on_conflict=user_id,movie_id".equals(query)
                || query.matches("user_id=eq\\." + uuidPattern + "&movie_id=eq\\.[1-9][0-9]*"));

    final String mediaIdPattern = "[A-Za-z0-9%._~-]+";
    final boolean validTimelineQuery =
        "rest/v1/media_timelines".equals(path)
                && query != null
                && ("on_conflict=media_id,owner_id".equals(query)
                    || query.matches(
                        "select=out_of_date&media_id=eq\\."
                            + mediaIdPattern
                            + "&owner_id=eq\\."
                            + uuidPattern))
            || "rest/v1/consolidated_warnings".equals(path)
                && (query == null
                    || query.matches(
                        "select=\\*&id=eq\\.[A-Za-z0-9%._~-]+&owner_id=eq\\." + uuidPattern)
                    || query.matches(
                        "media_id=eq\\." + mediaIdPattern + "&owner_id=eq\\." + uuidPattern)
                    || query.matches(
                        "select=\\*&media_id=eq\\."
                            + mediaIdPattern
                            + "&owner_id=eq\\."
                            + uuidPattern
                            + "&order=start_millis\\.asc\\.nullslast,id\\.asc"))
            || "rest/v1/community_trigger_warnings".equals(path)
                && query != null
                && (query.matches(
                        "select=id,media_id,author_id,description,severity,"
                            + "start_seconds,end_seconds,"
                            + "community_trigger_categories\\(name,display_name,description\\)"
                            + "&media_id=eq\\."
                            + mediaIdPattern
                            + "&order=created_at,id")
                    || query.matches(
                        "select=id,media_id,author_id,category_name,description,severity,"
                            + "start_seconds,"
                            + "end_seconds,"
                            + "community_trigger_categories\\(name,display_name,description\\)"
                            + "&media_id=eq\\."
                            + mediaIdPattern
                            + "&order=created_at,id")
                    || query.matches("select=media_id&id=eq\\." + uuidPattern))
            || "rest/v1/community_warning_display".equals(path)
                && query != null
                && (query.matches(
                        "select=id,media_id,author_id,description,severity,"
                            + "start_seconds,end_seconds,"
                            + "community_trigger_categories&media_id=eq\\."
                            + mediaIdPattern
                            + "&order=created_at,id")
                    || query.matches("select=id,media_id&id=eq\\." + uuidPattern))
            || "rest/v1/community_trigger_categories".equals(path)
                && "select=name,display_name,description&order=name".equals(query);

    final boolean validWarningReviewQuery =
        "rest/v1/community_warning_reviews".equals(path)
            && query != null
            && ("on_conflict=warning_id,reviewer_id".equals(query)
                || query.matches(
                    "select=id,warning_id,reviewer_id,start_timing,end_timing,description_accuracy,"
                        + "severity_accuracy&warning_id=in\\.\\("
                        + uuidPattern
                        + "(,"
                        + uuidPattern
                        + ")*\\)&order=created_at,id")
                || query.matches(
                    "select=warning_id,reviewer_id,start_review,end_review,description_review,"
                        + "severity_review&order=created_at&warning_id=in\\.\\("
                        + uuidPattern
                        + "(,"
                        + uuidPattern
                        + ")*\\)"));

    final boolean validQuery =
        query == null
            || validSavedMovieQuery
            || validTimelineQuery
            || validWarningReviewQuery
            || "grant_type=password".equals(query)
            || query.matches("user_id=eq\\." + uuidPattern)
            || query.matches("user_id=eq\\." + uuidPattern + "&select=\\*")
            || query.matches("id=eq\\." + uuidPattern)
            || (path.matches("functions/v1/[A-Za-z0-9_-]+") && validMovieQuery);

    if (!validQuery) {
      throw new IllegalArgumentException("Invalid request query.");
    }
  }
}
