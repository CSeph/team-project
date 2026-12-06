package data_access.movie;

import data_access.supabase.SupabaseHttpClient;
import entity.movie.Movie;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsDataAccessInterface;
import use_case.search_movie.MovieNotFoundException;
import use_case.search_movie.MovieServiceException;
import use_case.search_movie.SearchMovieDataAccessInterface;

/**
 * Retrieves native movie data through a public Supabase Edge Function instead of a client API key.
 *
 * <ul>
 *   <li>Input: search/details ports supply titles and provider identities; composition supplies
 *       HTTP.
 *   <li>Action: requests allowlisted proxy actions and reuses the native-field movie mapper.
 *   <li>Output: unchanged movie entities feed existing Swing presenters and MovieJsonOutput.
 * </ul>
 *
 * <p>SOLID: DIP implements existing use-case ports without changing their consumers. Pattern:
 * Adapter.
 */
public final class SupabaseMovieDataAccessObject
    implements SearchMovieDataAccessInterface, MovieDetailsDataAccessInterface {
  private final SupabaseHttpClient http;
  private final String endpoint;
  private final Set<String> genres = new ConcurrentSkipListSet<>(String.CASE_INSENSITIVE_ORDER);

  /**
   * Selects the default movie-api Edge Function.
   *
   * <ul>
   *   <li>Input: composition supplies a transport containing only public Supabase configuration.
   *   <li>Action: selects the movie-api function without any DoesTheDogDie client credential.
   *   <li>Output: the factory can inject this adapter into both movie retrieval ports.
   * </ul>
   *
   * <p>SOLID: DIP leaves deployment selection in composition. Pattern: Adapter construction.
   *
   * @param http bounded transport for the selected Supabase project
   */
  public SupabaseMovieDataAccessObject(SupabaseHttpClient http) {
    this(http, "movie-api");
  }

  /**
   * Selects an explicitly named public movie proxy.
   *
   * <ul>
   *   <li>Input: composition supplies transport and an Edge Function name.
   *   <li>Action: validates the function path segment and retains the transport.
   *   <li>Output: search and details use the same configured proxy.
   * </ul>
   *
   * <p>SOLID: SRP isolates deployment configuration from retrieval rules. Pattern: Adapter.
   *
   * @param http bounded project transport
   * @param functionName Edge Function name containing letters, digits, underscores, or hyphens
   */
  public SupabaseMovieDataAccessObject(SupabaseHttpClient http, String functionName) {
    this.http = Objects.requireNonNull(http);
    if (functionName == null || !functionName.matches("[A-Za-z0-9_-]+")) {
      throw new IllegalArgumentException("Use a valid movie proxy function name.");
    }
    endpoint = "functions/v1/" + functionName;
  }

  /**
   * Requests unique movie results while preserving native provider fields.
   *
   * <ul>
   *   <li>Input: SearchMovieInteractor supplies a title from the existing search controls.
   *   <li>Action: requests the search action, filters media categories, and validates each movie.
   *   <li>Output: immutable results and observed genres return through the search data-access port.
   * </ul>
   *
   * <p>SOLID: LSP preserves the existing movie-provider contract. Pattern: Adapter.
   *
   * @param query movie title supplied by the search input boundary
   * @return matching immutable movies
   */
  @Override
  public List<Movie> searchByTitle(String query) {
    if (query == null || query.isBlank() || query.trim().length() > 200) {
      throw new MovieServiceException("Enter a movie title of at most 200 characters.");
    }
    try {
      final JSONArray items = new JSONArray(request("search", "query", query.trim()));
      final List<Movie> movies = new ArrayList<>();
      final Set<String> identities = new HashSet<>();
      final Set<String> observedGenres = new HashSet<>();
      for (int index = 0; index < items.length(); index++) {
        final JSONObject item = items.getJSONObject(index);
        if (isMovie(item)) {
          final Movie movie = MovieJsonMapper.fromSearchApi(item);
          if (!identities.add(movie.getId())) {
            throw new MovieServiceException("The movie proxy returned duplicate movie identities.");
          }
          movies.add(movie);
          observedGenres.addAll(movie.getGenres());
        }
      }
      if (movies.isEmpty()) {
        throw new MovieNotFoundException();
      }
      genres.addAll(observedGenres);
      return List.copyOf(movies);
    } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
      throw invalidResponse();
    }
  }

  /**
   * Returns genres observed only in fully validated successful searches.
   *
   * <ul>
   *   <li>Input: the search interactor requests filter choices.
   *   <li>Action: snapshots the adapter's thread-safe observed-genre cache.
   *   <li>Output: existing filter presenters receive genre labels.
   * </ul>
   *
   * <p>SOLID: LSP preserves existing filter behavior. Pattern: Adapter.
   *
   * @return immutable, case-insensitively sorted genre labels
   */
  @Override
  public List<String> getAvailableGenres() {
    return List.copyOf(genres);
  }

  /**
   * Retrieves selected metadata and independently available community reports.
   *
   * <ul>
   *   <li>Input: MovieDetailsInteractor supplies the identity returned by search.
   *   <li>Action: validates selected metadata, then attempts the optional ratings action.
   *   <li>Output: existing details/JSON consumers receive a movie; failed reports remain
   *       unavailable.
   * </ul>
   *
   * <p>SOLID: LSP preserves partial-report failure behavior. Pattern: Adapter. Network IOExceptions
   * become service failures; optional report failures never imply that no triggers exist.
   *
   * @param id numeric provider identity selected by the caller
   * @return immutable selected metadata with report availability
   */
  @Override
  public Movie getMovie(String id) {
    if (id == null || !id.matches("[1-9][0-9]{0,18}")) {
      throw new MovieServiceException("Select a valid movie identity from the search results.");
    }
    try {
      Long.parseLong(id);
      final JSONObject item = new JSONObject(request("details", "id", id));
      if (!isMovie(item)) {
        throw new MovieNotFoundException();
      }
      if (!id.equals(MovieJsonMapper.fromSearchApi(item).getId())) {
        throw new MovieServiceException("The movie proxy returned a different movie identity.");
      }
      JSONArray ratings = new JSONArray();
      String warningFailure = null;
      try {
        ratings = new JSONArray(request("ratings", "id", id));
      } catch (MovieDataAccessException | JSONException exception) {
        warningFailure = "Does the Dog Die reports could not be loaded. Please retry.";
      }
      try {
        return MovieJsonMapper.fromApi(item, ratings, warningFailure);
      } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
        return MovieJsonMapper.fromApi(
            item,
            new JSONArray(),
            "Does the Dog Die reports were invalid and could not be displayed.");
      }
    } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
      throw invalidResponse();
    }
  }

  /**
   * Identifies the provider's movie category without changing native JSON.
   *
   * <ul>
   *   <li>Input: search or details supplies a native item object.
   *   <li>Action: checks numeric category 15, or the legacy Movie category name.
   *   <li>Output: movie retrieval excludes other media categories.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider categories at the external boundary. Pattern: Adapter helper.
   *
   * @param item native provider item
   * @return whether this item identifies a movie
   */
  private static boolean isMovie(JSONObject item) {
    final Object type = item.opt("itemTypeId");
    if (type instanceof Number) {
      return new BigDecimal(type.toString()).intValueExact() == 15;
    }
    final Object category = item.opt("itemTypeName");
    if (!(category instanceof String) || ((String) category).isBlank()) {
      throw new IllegalArgumentException("The native media category is missing or invalid.");
    }
    return "Movie".equalsIgnoreCase((String) category);
  }

  /**
   * Sends one allowlisted function action and translates transport/protocol failures safely.
   *
   * <ul>
   *   <li>Input: retrieval supplies a fixed action and its query or identity value.
   *   <li>Action: encodes query text, checks status/error envelopes, and preserves interruption.
   *   <li>Output: the native mapper receives response text or a controlled application failure.
   * </ul>
   *
   * <p>SOLID: SRP confines HTTP conventions to this adapter. Pattern: Adapter. The proxy preserves
   * provider error/message envelopes; raw server explanations are never included in public errors.
   *
   * @param action fixed search, details, or ratings action
   * @param parameter query or id parameter name
   * @param value user query or validated provider identity
   * @return successful native JSON response text
   */
  private String request(String action, String parameter, String value) {
    try {
      final HttpResponse<String> response =
          http.request(
              "GET",
              endpoint
                  + "?action="
                  + action
                  + "&"
                  + parameter
                  + "="
                  + URLEncoder.encode(value, StandardCharsets.UTF_8),
              null,
              null,
              null);
      final String code = errorCode(response.body());
      System.out.println("Movie proxy HTTP status: " + response.statusCode());
      System.out.println("Movie proxy response: " + response.body());
      if (response.statusCode() != 200 || code != null) {
        throw serviceFailure(response, code);
      }
      return response.body();
    } catch (HttpTimeoutException exception) {
      throw new MovieServiceException("The movie proxy timed out. Please retry.", exception);
    } catch (IOException exception) {
      throw new MovieServiceException(
          "The movie proxy could not be reached. Please retry.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new MovieServiceException("The movie proxy request was interrupted.", exception);
    }
  }

  /**
   * Reads an error marker without exposing any provider or gateway explanation.
   *
   * <ul>
   *   <li>Input: bounded response text from the proxy.
   *   <li>Action: inspects a top-level error field while leaving successful native data unchanged.
   *   <li>Output: status mapping receives the error code or a malformed-error marker.
   * </ul>
   *
   * <p>SOLID: SRP isolates protocol interpretation. Pattern: Adapter helper.
   *
   * @param body response text
   * @return error code/marker, or null when no error envelope exists
   */
  private static String errorCode(String body) {
    if (body == null || !body.stripLeading().startsWith("{")) {
      return null;
    }
    try {
      final JSONObject value = new JSONObject(body);
      if (!value.has("error")) {
        final Object gatewayCode = value.opt("code");
        return "NOT_FOUND".equals(gatewayCode) || "NOT_FOUND_FUNCTION_BLOB".equals(gatewayCode)
            ? "proxy_function_not_found"
            : null;
      }
      final Object error = value.opt("error");
      return error instanceof String ? (String) error : "";
    } catch (JSONException exception) {
      return null;
    }
  }

  /**
   * Separates Supabase access failures from provider credentials, quota, and missing movies.
   *
   * <ul>
   *   <li>Input: response status, headers, and an optional upstream error code.
   *   <li>Action: selects controlled recovery advice without copying server messages or tokens.
   *   <li>Output: existing movie presenters receive a typed, safe retrieval failure.
   * </ul>
   *
   * <p>SOLID: DIP expresses failures through application-owned exceptions. Pattern: Adapter. The
   * documented provider error/message form is retained by the proxy; HTTP failures take precedence.
   *
   * @param response bounded proxy response
   * @param code optional provider error code
   * @return safe application retrieval failure
   */
  private static MovieDataAccessException serviceFailure(
      HttpResponse<String> response, String code) {
    int status = response.statusCode();
    if (status == 200) {
      if ("not_found".equals(code)) {
        status = 404;
      } else if ("missing_api_key".equals(code) || "invalid_api_key".equals(code)) {
        status = 401;
      } else if ("upgrade_required".equals(code)) {
        status = 403;
      } else if ("rate_limit_exceeded".equals(code) || "monthly_limit_exceeded".equals(code)) {
        status = 429;
      }
    }
    if (status == 404) {
      if ("proxy_function_not_found".equals(code)
          || response.headers().firstValue("sb-error-code").isPresent()) {
        return new MovieServiceException(
            "The movie proxy function is unavailable. Check its deployment.");
      }
      return new MovieNotFoundException();
    }
    if (status == 401) {
      return new MovieServiceException(
          "missing_api_key".equals(code) || "invalid_api_key".equals(code)
              ? "The movie provider credential configured on the server is missing or rejected."
              : "Supabase rejected access to the movie proxy. "
                  + "Check its public client configuration.");
    }
    if (status == 403) {
      return new MovieServiceException(
          "upgrade_required".equals(code)
              ? "This movie provider endpoint requires a higher API tier."
              : "Supabase denied access to the movie proxy.");
    }
    if (status == 429) {
      if ("monthly_limit_exceeded".equals(code)) {
        return new MovieServiceException(
            "The movie provider monthly request quota has been reached.");
      }
      final String retry = response.headers().firstValue("Retry-After").orElse("").trim();
      return new MovieServiceException(
          "Movie service rate limit reached. "
              + (retry.matches("[0-9]{1,9}")
                  ? "Retry after " + retry + " seconds."
                  : "Please retry later."));
    }
    return new MovieServiceException(
        status == 200
            ? "The movie proxy returned an error instead of movie information."
            : "The movie proxy is unavailable (HTTP " + status + ").");
  }

  /**
   * Replaces malformed external content with a safe application explanation.
   *
   * <ul>
   *   <li>Input: a parsing or identity-validation catch detects invalid native data.
   *   <li>Action: avoids attaching parser messages that might contain untrusted response text.
   *   <li>Output: callers receive the existing controlled service-failure type.
   * </ul>
   *
   * <p>SOLID: SRP isolates external failure translation. Pattern: Adapter helper.
   *
   * @return controlled invalid-response failure
   */
  private static MovieServiceException invalidResponse() {
    return new MovieServiceException("The movie proxy returned invalid movie information.");
  }
}
