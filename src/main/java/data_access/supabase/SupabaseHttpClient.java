package data_access.supabase;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class SupabaseHttpClient {
  private static final Duration REQUEST_TIMEOUT =
          Duration.ofSeconds(30);

  private final HttpClient httpClient;
  private final String baseUrl;
  private final String apiKey;

  public SupabaseHttpClient() {
    this(
            SupabaseConfig.SUPABASE_URL,
            SupabaseConfig.SUPABASE_KEY
    );
  }

  public SupabaseHttpClient(String baseUrl, String apiKey) {
    this.baseUrl = validateBaseUrl(baseUrl);
    this.apiKey = validateApiKey(apiKey);

    this.httpClient = HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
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
                    .timeout(REQUEST_TIMEOUT)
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

    final boolean validQuery =
            query == null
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