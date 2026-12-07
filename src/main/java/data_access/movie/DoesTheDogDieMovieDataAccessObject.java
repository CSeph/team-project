package data_access.movie;

import entity.movie.Movie;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsDataAccessInterface;
import use_case.search_movie.MovieNotFoundException;
import use_case.search_movie.MovieServiceException;
import use_case.search_movie.SearchMovieDataAccessInterface;

/**
 * DoesTheDogDieMovieDataAccessObject coordinates movie use-case queries and the configured HTTP
 * transport.
 *
 * <ul>
 *   <li>Input: movie use-case queries and the configured HTTP transport.
 *   <li>Action: serves its movie use-case data-access boundaries responsibility through movie
 *       boundaries.
 *   <li>Output: results return to the calling movie component.
 * </ul>
 *
 * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
 * Pattern: Adapter.
 */
public final class DoesTheDogDieMovieDataAccessObject
    implements SearchMovieDataAccessInterface, MovieDetailsDataAccessInterface {
  private static final URI BASE = URI.create("https://www.doesthedogdie.com/api/v3/");
  private final HttpClient client;
  private final String apiKey;
  private final URI base;
  private final Duration timeout;
  private final Set<String> availableGenres =
      new java.util.concurrent.ConcurrentSkipListSet<>(String.CASE_INSENSITIVE_ORDER);

  /**
   * Configures movie transport and validates its endpoint.
   *
   * <ul>
   *   <li>Input: HTTP client, credential, endpoint and timeout from composition.
   *   <li>Action: configures movie transport and validates its endpoint.
   *   <li>Output: the two movie data-access ports.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param client client supplied by the caller for this operation
   * @param apiKey apiKey supplied by the caller for this operation
   */
  public DoesTheDogDieMovieDataAccessObject(HttpClient client, String apiKey) {
    this(client, apiKey, BASE, Duration.ofSeconds(15));
  }

  /**
   * Configures movie transport and validates its endpoint.
   *
   * <ul>
   *   <li>Input: HTTP client, credential, endpoint and timeout from composition.
   *   <li>Action: configures movie transport and validates its endpoint.
   *   <li>Output: the two movie data-access ports.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param client client supplied by the caller for this operation
   * @param apiKey apiKey supplied by the caller for this operation
   * @param base base supplied by the caller for this operation
   * @param timeout timeout supplied by the caller for this operation
   */
  public DoesTheDogDieMovieDataAccessObject(
      HttpClient client, String apiKey, URI base, Duration timeout) {
    this.client = Objects.requireNonNull(client);
    this.apiKey = apiKey;
    Objects.requireNonNull(base);
    this.timeout = Objects.requireNonNull(timeout);
    final boolean loopback =
        "http".equals(base.getScheme())
            && ("127.0.0.1".equals(base.getHost()) || "localhost".equals(base.getHost()));
    if (!("https".equals(base.getScheme()) || loopback)
        || base.getHost() == null
        || base.getUserInfo() != null
        || base.getQuery() != null
        || base.getFragment() != null
        || client.followRedirects() != HttpClient.Redirect.NEVER
        || timeout.isNegative()
        || timeout.isZero()) {
      throw new IllegalArgumentException(
          "Use HTTPS, no redirects, and a positive request timeout.");
    }
    this.base = URI.create(base.toString().endsWith("/") ? base.toString() : base + "/");
  }

  /**
   * Retrieves and validates unique movie search results.
   *
   * <ul>
   *   <li>Input: a title from SearchMovieInteractor.
   *   <li>Action: retrieves and validates unique movie search results.
   *   <li>Output: immutable movie results through SearchMovieDataAccessInterface.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param query query supplied by the caller for this operation
   * @return result supplied to immutable movie results through SearchMovieDataAccessInterface
   */
  public List<Movie> searchByTitle(String query) {
    if (query == null || query.isBlank() || query.trim().length() > 200) {
      throw new MovieServiceException("Enter a movie title of at most 200 characters.");
    }
    try {
      final JSONArray items =
          new JSONArray(
              request("items?q=" + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8)));
      final List<Movie> movies = new ArrayList<>();
      final Set<String> ids = new HashSet<>();
      for (int index = 0; index < items.length(); index++) {
        final JSONObject item = items.getJSONObject(index);
        if (isMovie(item)) {
          final Movie movie = MovieJsonMapper.fromSearchApi(item);
          if (!ids.add(movie.getId())) {
            throw new MovieServiceException("The service returned duplicate movie identities.");
          }
          movies.add(movie);
          availableGenres.addAll(movie.getGenres());
        }
      }
      if (movies.isEmpty()) {
        throw new MovieNotFoundException();
      }
      return List.copyOf(movies);
    } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
      throw invalidResponse(exception);
    }
  }

  /**
   * Returns genres observed in successful searches.
   *
   * <ul>
   *   <li>Input: the adapter genre cache.
   *   <li>Action: returns genres observed in successful searches.
   *   <li>Output: the search filter-options output boundary.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @return result supplied to the search filter-options output boundary
   */
  public List<String> getAvailableGenres() {
    return List.copyOf(availableGenres);
  }

  /**
   * Retrieves selected metadata and available community reports.
   *
   * <ul>
   *   <li>Input: a selected provider ID from MovieDetailsInteractor.
   *   <li>Action: retrieves selected metadata and available community reports.
   *   <li>Output: MovieDetailsDataAccessInterface as an immutable movie.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param id id supplied by the caller for this operation
   * @return result supplied to MovieDetailsDataAccessInterface as an immutable movie
   */
  public Movie getMovie(String id) {
    if (id == null || !id.matches("[1-9][0-9]{0,18}")) {
      throw new MovieServiceException("Select a valid movie identity from the search results.");
    }
    try {
      Long.parseLong(id);
      final JSONObject item = new JSONObject(request("items/" + id));
      if (!isMovie(item)) {
        throw new MovieNotFoundException();
      }
      if (!id.equals(MovieJsonMapper.fromSearchApi(item).getId())) {
        throw new MovieServiceException("The service returned a different movie identity.");
      }
      JSONArray ratings = new JSONArray();
      String warningFailure = null;
      try {
        ratings = new JSONArray(request("items/" + id + "/ratings"));
      } catch (MovieDataAccessException | JSONException exception) {
        warningFailure = "Does the Dog Die reports could not be loaded. Please retry.";
      }
      try {
        return MovieJsonMapper.fromApi(item, ratings, warningFailure);
      } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
        // Metadata remains usable if only the optional reports are malformed.
        return MovieJsonMapper.fromApi(
            item,
            new JSONArray(),
            "Does the Dog Die reports were invalid and could not be displayed.");
      }
    } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
      throw invalidResponse(exception);
    }
  }

  /**
   * Checks the provider media category.
   *
   * <ul>
   *   <li>Input: an item returned by the provider.
   *   <li>Action: checks the provider media category.
   *   <li>Output: search and details media validation.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param item item supplied by the caller for this operation
   * @return result supplied to search and details media validation
   */
  private boolean isMovie(JSONObject item) {
    final Object itemType = item.opt("itemTypeId");
    return itemType instanceof Number
        ? new BigDecimal(itemType.toString()).intValueExact() == 15
        : "Movie".equalsIgnoreCase(item.optString("itemTypeName", ""));
  }

  /**
   * Executes a bounded request and translates service failures.
   *
   * <ul>
   *   <li>Input: a relative endpoint from search or details retrieval.
   *   <li>Action: checks HTTP status and the API's JSON error envelope before parsing movie data.
   *   <li>Output: validated response text for the JSON mapper.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * <p>API failure contract: DoesTheDogDie returns a JSON object containing {@code error} and
   * {@code message} with HTTP 401, 403, 404, or 429. This method translates that envelope and
   * {@code Retry-After}; it also rejects an error envelope incorrectly returned with HTTP 200.
   * Network {@link IOException}s have no API response and remain distinct transport failures.
   *
   * @param path path supplied by the caller for this operation
   * @return result supplied to validated response text for the JSON mapper
   * @see <a href="https://www.doesthedogdie.com/api/3.0#errors">Provider error contract</a>
   */
  private String request(String path) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new MovieServiceException("Set DDD_API_KEY before requesting movie information.");
    }
    if (apiKey.chars().anyMatch(character -> character < 33 || character > 126)) {
      throw new MovieServiceException(
          "The movie API key contains invalid characters. "
              + "Check DDD_API_KEY or local configuration.");
    }
    final HttpRequest request =
        HttpRequest.newBuilder(base.resolve(path))
            .timeout(timeout)
            .header("X-API-KEY", apiKey)
            .header("Accept", "application/json")
            .GET()
            .build();
    try {
      final HttpResponse<String> response =
          client.send(request, info -> new BoundedBodySubscriber());
      final String errorCode = errorCode(response.body());
      if (response.statusCode() != 200 || errorCode != null) {
        throw serviceFailure(response, errorCode);
      }
      return response.body();
    } catch (HttpTimeoutException exception) {
      throw new MovieServiceException("The movie service timed out. Please retry.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new MovieServiceException("The movie request was interrupted.", exception);
    } catch (IOException exception) {
      throw new MovieServiceException(
          "The movie service could not be reached. Please retry.", exception);
    }
  }

  /**
   * Reads the machine-readable part of the provider's failure envelope.
   *
   * <ul>
   *   <li>Input: bounded response text supplied by the HTTP request.
   *   <li>Action: recognizes a top-level JSON {@code error} without displaying response content.
   *   <li>Output: its code selects a safe application explanation, or null denotes no envelope.
   * </ul>
   *
   * <p>SOLID: SRP confines protocol interpretation to the HTTP adapter. Pattern: Adapter. The API
   * requires errors in {@code {"error":"code","message":"description"}} form; the untrusted
   * human-readable message is deliberately not echoed or logged.
   *
   * @param body provider response text, which may be malformed or missing
   * @return an error code, an empty marker for a malformed error field, or null without an error
   */
  private static String errorCode(String body) {
    if (body == null || !body.stripLeading().startsWith("{")) {
      return null;
    }
    try {
      final JSONObject value = new JSONObject(body);
      if (!value.has("error")) {
        return null;
      }
      final Object code = value.opt("error");
      return code instanceof String ? (String) code : "";
    } catch (JSONException exception) {
      // The caller's ordinary movie parser reports malformed non-envelope JSON safely.
      return null;
    }
  }

  /**
   * Translates documented HTTP statuses and JSON codes into the existing failure boundary.
   *
   * <ul>
   *   <li>Input: a response and its optional machine-readable error code.
   *   <li>Action: distinguishes authentication, tier, not-found, minute, and monthly limits.
   *   <li>Output: the movie use case receives a controlled exception suitable for presentation.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider error conventions outside business rules. Pattern: Adapter. These
   * branches implement DoesTheDogDie's {@code missing_api_key}, {@code invalid_api_key}, {@code
   * upgrade_required}, {@code not_found}, {@code rate_limit_exceeded}, and {@code
   * monthly_limit_exceeded} JSON codes. HTTP status takes precedence if the two disagree. No
   * automatic retry is scheduled, avoiding additional rate-limited requests.
   *
   * @param response bounded HTTP response returned by the provider
   * @param code top-level JSON error code, or null without a usable envelope
   * @return application failure matching the provider's documented response form
   * @see <a href="https://www.doesthedogdie.com/api/3.0#errors">Provider error contract</a>
   */
  private static MovieDataAccessException serviceFailure(
      HttpResponse<String> response, String code) {
    int status = response.statusCode();
    if (status == 200) {
      // Defensive handling only: documented provider failures use non-success HTTP statuses.
      if ("missing_api_key".equals(code) || "invalid_api_key".equals(code)) {
        status = 401;
      } else if ("upgrade_required".equals(code)) {
        status = 403;
      } else if ("not_found".equals(code)) {
        status = 404;
      } else if ("rate_limit_exceeded".equals(code) || "monthly_limit_exceeded".equals(code)) {
        status = 429;
      }
    }
    if (status == 404) {
      return new MovieNotFoundException();
    }
    if (status == 401) {
      return new MovieServiceException(
          "missing_api_key".equals(code)
              ? "The movie service requires DDD_API_KEY. Check your local run configuration."
              : "The movie service rejected DDD_API_KEY.");
    }
    if (status == 403) {
      return new MovieServiceException(
          "upgrade_required".equals(code)
              ? "This movie endpoint requires a higher API tier."
              : "The API account cannot access this movie information.");
    }
    if (status == 429) {
      if ("monthly_limit_exceeded".equals(code)) {
        return new MovieServiceException(
            "Monthly movie API request limit reached. Check your API account quota.");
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
            ? "The movie service returned an error instead of movie information."
            : "Movie service unavailable (HTTP " + status + ").");
  }

  /**
   * Translates invalid provider content without exposing credentials.
   *
   * <ul>
   *   <li>Input: a parsing failure at the external boundary.
   *   <li>Action: translates invalid provider content without exposing credentials.
   *   <li>Output: an application data-access exception.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param cause cause supplied by the caller for this operation
   * @return result supplied to an application data-access exception
   */
  private MovieDataAccessException invalidResponse(RuntimeException cause) {
    return new MovieServiceException(
        "The movie service returned invalid movie information.", cause);
  }

  /**
   * Bounds transport bytes before the JSON library receives the complete response.
   *
   * <ul>
   *   <li>Input: response subscription callbacks from the HTTP client.
   *   <li>Action: checks the byte limit and delegates accepted events to the text subscriber.
   *   <li>Output: bounded response text completes the HTTP request.
   * </ul>
   *
   * <p>SOLID: OCP adds a size limit without changing the JDK subscriber. Pattern: Decorator.
   */
  private static final class BoundedBodySubscriber implements HttpResponse.BodySubscriber<String> {
    private static final int MAX_BYTES = 2_000_000;
    private final HttpResponse.BodySubscriber<String> delegate =
        HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
    private Flow.Subscription subscription;
    private int received;
    private boolean finished;

    /**
     * Exposes the bounded response completion stage.
     *
     * <ul>
     *   <li>Input: the HTTP client body-subscriber contract.
     *   <li>Action: exposes the bounded response completion stage.
     *   <li>Output: the HTTP response pipeline.
     * </ul>
     *
     * <p>SOLID: OCP adds bounds while retaining the JDK subscriber contract. Pattern: Decorator.
     *
     * @return result supplied to the HTTP response pipeline
     */
    public CompletionStage<String> getBody() {
      return delegate.getBody();
    }

    /**
     * Registers one response subscription.
     *
     * <ul>
     *   <li>Input: the HTTP client subscription callback.
     *   <li>Action: registers one response subscription.
     *   <li>Output: the bounded transport subscriber.
     * </ul>
     *
     * <p>SOLID: OCP adds bounds while retaining the JDK subscriber contract. Pattern: Decorator.
     *
     * @param upstream upstream supplied by the caller for this operation
     */
    public void onSubscribe(Flow.Subscription upstream) {
      if (subscription != null) {
        upstream.cancel();
        return;
      }
      subscription = upstream;
      delegate.onSubscribe(upstream);
    }

    /**
     * Checks the response size before forwarding bytes.
     *
     * <ul>
     *   <li>Input: response buffers from the HTTP client.
     *   <li>Action: checks the response size before forwarding bytes.
     *   <li>Output: the delegated text subscriber or a size failure.
     * </ul>
     *
     * <p>SOLID: OCP adds bounds while retaining the JDK subscriber contract. Pattern: Decorator.
     *
     * @param buffers buffers supplied by the caller for this operation
     */
    public void onNext(List<ByteBuffer> buffers) {
      if (finished) {
        return;
      }
      for (ByteBuffer buffer : buffers) {
        if (buffer.remaining() > MAX_BYTES - received) {
          finished = true;
          subscription.cancel();
          delegate.onError(new IOException("Movie response exceeds the supported size."));
          return;
        }
        received += buffer.remaining();
      }
      delegate.onNext(buffers);
    }

    /**
     * Forwards one terminal transport failure.
     *
     * <ul>
     *   <li>Input: an HTTP subscription failure.
     *   <li>Action: forwards one terminal transport failure.
     *   <li>Output: the delegated response completion stage.
     * </ul>
     *
     * <p>SOLID: OCP adds bounds while retaining the JDK subscriber contract. Pattern: Decorator.
     *
     * @param exception exception supplied by the caller for this operation
     */
    public void onError(Throwable exception) {
      if (!finished) {
        finished = true;
        delegate.onError(exception);
      }
    }

    /**
     * Completes a successful response exactly once.
     *
     * <ul>
     *   <li>Input: the HTTP client completion callback.
     *   <li>Action: completes a successful response exactly once.
     *   <li>Output: the delegated response completion stage.
     * </ul>
     *
     * <p>SOLID: OCP adds bounds while retaining the JDK subscriber contract. Pattern: Decorator.
     */
    public void onComplete() {
      if (!finished) {
        finished = true;
        delegate.onComplete();
      }
    }
  }
}
