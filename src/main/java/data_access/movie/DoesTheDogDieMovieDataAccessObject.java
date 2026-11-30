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
        warningFailure = "Community reports could not be loaded. Please retry.";
      }
      try {
        return MovieJsonMapper.fromApi(item, ratings, warningFailure);
      } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
        // Metadata remains usable if only the optional reports are malformed.
        return MovieJsonMapper.fromApi(
            item, new JSONArray(), "Community reports were invalid and could not be displayed.");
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
   *   <li>Action: executes a bounded request and translates service failures.
   *   <li>Output: validated response text for the JSON mapper.
   * </ul>
   *
   * <p>SOLID: DIP implements application-owned ports without leaking HTTP into business rules.
   * Pattern: Adapter.
   *
   * @param path path supplied by the caller for this operation
   * @return result supplied to validated response text for the JSON mapper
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
      final int status = response.statusCode();
      if (status == 404) {
        throw new MovieNotFoundException();
      }
      if (status == 401) {
        throw new MovieServiceException("The movie service rejected DDD_API_KEY.");
      }
      if (status == 403) {
        throw new MovieServiceException("The API account cannot access this movie information.");
      }
      if (status == 429) {
        throw new MovieServiceException("Movie service rate limit reached. Please retry later.");
      }
      if (status != 200) {
        throw new MovieServiceException("Movie service unavailable (HTTP " + status + ").");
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
