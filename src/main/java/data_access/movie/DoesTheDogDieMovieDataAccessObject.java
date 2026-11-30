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
import use_case.search_movie.SearchMovieDataAccessInterface;

/** Adapter for the official movie-search, item-detail, and community-report endpoints. */
public final class DoesTheDogDieMovieDataAccessObject
    implements SearchMovieDataAccessInterface, MovieDetailsDataAccessInterface {
  private static final URI BASE = URI.create("https://www.doesthedogdie.com/api/v3/");
  private final HttpClient client;
  private final String apiKey;
  private final URI base;
  private final Duration timeout;
  private final Set<String> availableGenres =
      new java.util.concurrent.ConcurrentSkipListSet<>(String.CASE_INSENSITIVE_ORDER);

  /** Creates a provider adapter using a runtime key and the official HTTPS endpoints. */
  public DoesTheDogDieMovieDataAccessObject(HttpClient client, String apiKey) {
    this(client, apiKey, BASE, Duration.ofSeconds(15));
  }

  /** Injects endpoint and timeout for deterministic loopback HTTP integration tests. */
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

  @Override
  public List<Movie> searchByTitle(String query) {
    if (query == null || query.isBlank() || query.trim().length() > 200) {
      throw new MovieDataAccessException("Enter a movie title of at most 200 characters.");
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
            throw new MovieDataAccessException("The service returned duplicate movie identities.");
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

  /** Returns genres observed in successful searches; the API has no all-genres endpoint. */
  @Override
  public List<String> getAvailableGenres() {
    return List.copyOf(availableGenres);
  }

  @Override
  public Movie getMovie(String id) {
    if (id == null || !id.matches("[1-9][0-9]{0,18}")) {
      throw new MovieDataAccessException("Select a valid movie identity from the search results.");
    }
    try {
      Long.parseLong(id);
      final JSONObject item = new JSONObject(request("items/" + id));
      if (!isMovie(item)) {
        throw new MovieNotFoundException();
      }
      if (!id.equals(MovieJsonMapper.fromSearchApi(item).getId())) {
        throw new MovieDataAccessException("The service returned a different movie identity.");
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

  private boolean isMovie(JSONObject item) {
    final Object itemType = item.opt("itemTypeId");
    return itemType instanceof Number
        ? new BigDecimal(itemType.toString()).intValueExact() == 15
        : "Movie".equalsIgnoreCase(item.optString("itemTypeName", ""));
  }

  private String request(String path) {
    if (apiKey == null || apiKey.isBlank()) {
      throw new MovieDataAccessException("Set DDD_API_KEY before requesting movie information.");
    }
    if (apiKey.chars().anyMatch(character -> character < 33 || character > 126)) {
      throw new MovieDataAccessException(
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
        throw new MovieDataAccessException("The movie service rejected DDD_API_KEY.");
      }
      if (status == 403) {
        throw new MovieDataAccessException("The API account cannot access this movie information.");
      }
      if (status == 429) {
        throw new MovieDataAccessException("Movie service rate limit reached. Please retry later.");
      }
      if (status != 200) {
        throw new MovieDataAccessException("Movie service unavailable (HTTP " + status + ").");
      }
      return response.body();
    } catch (HttpTimeoutException exception) {
      throw new MovieDataAccessException("The movie service timed out. Please retry.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new MovieDataAccessException("The movie request was interrupted.", exception);
    } catch (IOException exception) {
      throw new MovieDataAccessException(
          "The movie service could not be reached. Please retry.", exception);
    }
  }

  private MovieDataAccessException invalidResponse(RuntimeException cause) {
    return new MovieDataAccessException(
        "The movie service returned invalid movie information.", cause);
  }

  /** Bounds transport bytes before the JSON library receives the complete response. */
  private static final class BoundedBodySubscriber implements HttpResponse.BodySubscriber<String> {
    private static final int MAX_BYTES = 2_000_000;
    private final HttpResponse.BodySubscriber<String> delegate =
        HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
    private Flow.Subscription subscription;
    private int received;
    private boolean finished;

    @Override
    public CompletionStage<String> getBody() {
      return delegate.getBody();
    }

    @Override
    public void onSubscribe(Flow.Subscription upstream) {
      if (subscription != null) {
        upstream.cancel();
        return;
      }
      subscription = upstream;
      delegate.onSubscribe(upstream);
    }

    @Override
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

    @Override
    public void onError(Throwable exception) {
      if (!finished) {
        finished = true;
        delegate.onError(exception);
      }
    }

    @Override
    public void onComplete() {
      if (!finished) {
        finished = true;
        delegate.onComplete();
      }
    }
  }
}
