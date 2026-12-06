package data_access.supabase;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

public final class SupabaseHttpClient {
  private static final Duration REQUEST_TIMEOUT =
          Duration.ofSeconds(30);

  private final HttpClient httpClient;
  private final String baseUrl;
  private final String apiKey;
  private final Duration requestTimeout;

  public SupabaseHttpClient() {
    this(
            SupabaseConfig.SUPABASE_URL,
            SupabaseConfig.SUPABASE_KEY
    );
  }

  public SupabaseHttpClient(String baseUrl, String apiKey) {
    this(HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build(), URI.create(validateBaseUrl(baseUrl)), apiKey, REQUEST_TIMEOUT);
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
            || timeout.isZero() || timeout.isNegative()) {
      throw new IllegalArgumentException("Use a nonredirecting client and positive timeout.");
    }
  }

  public HttpResponse<String> request(
          String method,
          String relativePath,
          String accessToken,
          String body,
          String prefer)
          throws IOException, InterruptedException {

    validateMethod(method);
    validateRelativePath(relativePath);

    final String url = baseUrl + "/" + relativePath;

    final HttpRequest.Builder requestBuilder =
            HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .header("apikey", apiKey)
                    .header("Accept", "application/json");

    if (body != null) {
      requestBuilder.header(
              "Content-Type",
              "application/json"
      );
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
            HttpResponse.BodyHandlers.ofString()
    );
  }

  private static String validateBaseUrl(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
              "Supabase URL is not configured."
      );
    }

    final URI uri = URI.create(value);

    final String scheme = uri.getScheme();

    final boolean secure =
            "https".equalsIgnoreCase(scheme);

    final boolean local =
            "http".equalsIgnoreCase(scheme)
                    && ("localhost".equalsIgnoreCase(uri.getHost())
                    || "127.0.0.1".equals(uri.getHost()));

    if ((!secure && !local)
            || uri.getHost() == null
            || uri.getUserInfo() != null
            || uri.getQuery() != null
            || uri.getFragment() != null
            || (uri.getPath() != null
            && !uri.getPath().isEmpty()
            && !"/".equals(uri.getPath()))) {

      throw new IllegalArgumentException(
              "Invalid Supabase URL."
      );
    }

    return value.replaceAll("/+$", "");
  }

  private static String validateApiKey(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
              "Supabase API key is not configured."
      );
    }

    final String lower = value.toLowerCase();

    if (lower.contains("service_role")
            || lower.contains("secret")
            || lower.contains("sb_secret")) {

      throw new IllegalArgumentException(
              "A privileged Supabase key cannot be used in the desktop app."
      );
    }
    return value;
  }

  private static void validateMethod(String method) {
    if (method == null || !method.matches("GET|POST|PUT|PATCH|DELETE|HEAD")) {
      throw new IllegalArgumentException("Unsupported HTTP method.");
    }
  }

  private static void validateRelativePath(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      throw new IllegalArgumentException(
              "Request path is required."
      );
    }

    final String[] parts = relativePath.split("\\?", 2);

    final String path = parts[0];

    final String query =
            parts.length > 1 ? parts[1] : null;

    if (!path.matches(
            "[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")) {

      throw new IllegalArgumentException(
              "Invalid request path."
      );
    }

    final String uuidPattern =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{12}";

    final boolean validMovieQuery =
            query != null
                    && (
                    query.matches(
                            "action=search&query=[A-Za-z0-9%+._~-]+")
                            || query.matches(
                            "action=details&id=[0-9]+")
                            || query.matches(
                            "action=ratings&id=[0-9]+")
            );

    // These are the existing saved-movie adapter's owner-filtered read, upsert, and delete forms.
    final boolean validSavedMovieQuery =
            "rest/v1/movie_saved_items".equals(path)
                    && query != null
                    && (
                    query.matches("select=user_id,movie_id,metadata,vote_average&user_id=eq\\."
                            + uuidPattern + "&order=saved_at\\.asc,movie_id\\.asc&limit=501")
                            || "on_conflict=user_id,movie_id".equals(query)
                            || query.matches("user_id=eq\\." + uuidPattern
                            + "&movie_id=eq\\.[1-9][0-9]*")
            );

    final String mediaIdPattern = "[A-Za-z0-9%._~-]+";
    final boolean validTimelineQuery =
            "rest/v1/media_timelines".equals(path)
                    && query != null
                    && ("on_conflict=media_id,owner_id".equals(query)
                    || query.matches("select=out_of_date&media_id=eq\\." + mediaIdPattern
                    + "&owner_id=eq\\." + uuidPattern))
            || "rest/v1/consolidated_warnings".equals(path)
                    && (query == null
                    || query.matches(
                    "select=\\*&id=eq\\.[A-Za-z0-9%._~-]+&owner_id=eq\\." + uuidPattern)
                    || query.matches("media_id=eq\\." + mediaIdPattern
                    + "&owner_id=eq\\." + uuidPattern)
                    || query.matches("select=\\*&media_id=eq\\." + mediaIdPattern
                    + "&owner_id=eq\\." + uuidPattern
                    + "&order=start_millis\\.asc\\.nullslast,id\\.asc"))
            || "rest/v1/community_trigger_warnings".equals(path)
                    && query != null
                    && (query.matches(
                    "select=id,media_id,author_id,description,severity,start_seconds,end_seconds,"
                            + "community_trigger_categories\\(name,display_name,description\\)"
                            + "&media_id=eq\\." + mediaIdPattern + "&order=created_at,id")
                    || query.matches(
                    "select=id,media_id,author_id,category_name,description,severity,start_seconds,"
                            + "end_seconds,"
                            + "community_trigger_categories\\(name,display_name,description\\)"
                            + "&media_id=eq\\." + mediaIdPattern + "&order=created_at,id")
                    || query.matches("select=media_id&id=eq\\." + uuidPattern))
            || "rest/v1/community_warning_display".equals(path)
                    && query != null
                    && (query.matches(
                            "select=id,media_id,author_id,description,severity,start_seconds,end_seconds,"
                                + "community_trigger_categories&media_id=eq\\." + mediaIdPattern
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
                            + "severity_accuracy&warning_id=in\\.\\(" + uuidPattern
                            + "(," + uuidPattern + ")*\\)&order=created_at,id")
                    || query.matches(
                    "select=warning_id,reviewer_id,start_review,end_review,description_review,"
                            + "severity_review&order=created_at&warning_id=in\\.\\(" + uuidPattern
                            + "(," + uuidPattern + ")*\\)"));

    final boolean validQuery =
            query == null
                    || validSavedMovieQuery
                    || validTimelineQuery
                    || validWarningReviewQuery
                    || "grant_type=password".equals(query)
                    || query.matches(
                    "user_id=eq\\." + uuidPattern)
                    || query.matches(
                    "user_id=eq\\." + uuidPattern
                            + "&select=\\*")
                    || query.matches(
                    "id=eq\\." + uuidPattern)
                    || (
                    path.matches(
                            "functions/v1/[A-Za-z0-9_-]+")
                            && validMovieQuery
            );

    if (!validQuery) {
      throw new IllegalArgumentException(
              "Invalid request query."
      );
    }
  }
}
