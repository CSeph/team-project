package app;

import data_access.movie.DoesTheDogDieMovieDataAccessObject;
import data_access.movie.InMemoryMovieDataAccessObject;
import data_access.movie.SampleMovies;
import entity.movie.Movie;
import interface_adapter.movie_api.MovieJsonOutput;
import interface_adapter.movie_api.MovieJsonService;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import use_case.movie_details.MovieDetailsDataAccessInterface;
import use_case.movie_details.MovieDetailsInputBoundary;
import use_case.movie_details.MovieDetailsInteractor;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.search_movie.MovieNotFoundException;
import use_case.search_movie.SearchMovieDataAccessInterface;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInteractor;
import use_case.search_movie.SearchMovieOutputBoundary;

/** Composition root for interchangeable movie providers and the two reusable movie outputs. */
public final class MovieApiFactory {
  private final SearchMovieDataAccessInterface searches;
  private final MovieDetailsDataAccessInterface details;

  /** Injects movie provider ports, including deterministic offline providers for tests. */
  public MovieApiFactory(
      SearchMovieDataAccessInterface searches, MovieDetailsDataAccessInterface details) {
    this.searches = Objects.requireNonNull(searches);
    this.details = Objects.requireNonNull(details);
  }

  /** Uses the official HTTPS API and a runtime key; never writes the key to disk. */
  public static MovieApiFactory fromEnvironment() {
    final String key = System.getenv("DDD_API_KEY");
    if (key == null || key.isBlank()) {
      throw new IllegalStateException("Set DDD_API_KEY to use the live movie API.");
    }
    return usingKey(key.trim());
  }

  /**
   * Configures the live API from runtime settings or the bundled project configuration. The
   * existing application never silently switches to sample movies when a key is absent.
   */
  public static MovieApiFactory fromConfiguration() {
    return usingKey(resolveKey(System.getenv(), System.getProperties()));
  }

  static String resolveKey(Map<String, String> environment, Properties system) {
    final String runtimeKey = configuredKey(environment, system);
    if (runtimeKey != null) {
      return runtimeKey;
    }
    try (InputStream input = MovieApiFactory.class.getResourceAsStream("/movie-api.properties")) {
      if (input == null) {
        return null;
      }
      final Properties shared = new Properties();
      try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
        shared.load(reader);
      }
      return nonblank(shared.getProperty("DDD_API_KEY"));
    } catch (IOException | IllegalArgumentException exception) {
      throw new IllegalStateException(
          "Cannot read the bundled movie API configuration.", exception);
    }
  }

  static String configuredKey(Map<String, String> environment, Properties system) {
    final String environmentKey = nonblank(environment.get("DDD_API_KEY"));
    if (environmentKey != null) {
      return environmentKey;
    }
    final String propertyKey = nonblank(system.getProperty("ddd.api.key"));
    if (propertyKey != null) {
      return propertyKey;
    }
    final String home = nonblank(system.getProperty("user.home"));
    if (home == null) {
      return null;
    }
    final Path file = Path.of(home, ".trigger-warning", "api.properties");
    if (!Files.exists(file)) {
      return null;
    }
    final Properties settings = new Properties();
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      settings.load(reader);
    } catch (IOException | IllegalArgumentException exception) {
      throw new IllegalStateException(
          "Cannot read the local movie API configuration. Set DDD_API_KEY or repair " + file,
          exception);
    }
    return nonblank(settings.getProperty("DDD_API_KEY"));
  }

  private static String nonblank(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static MovieApiFactory usingKey(String key) {
    final HttpClient client =
        HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(8))
            .build();
    final DoesTheDogDieMovieDataAccessObject movies =
        new DoesTheDogDieMovieDataAccessObject(client, key);
    return new MovieApiFactory(movies, movies);
  }

  /** Creates an explicitly offline provider that preserves the project's existing sample data. */
  public static MovieApiFactory sampleData() {
    final List<Movie> samples = SampleMovies.all();
    return new MovieApiFactory(
        new InMemoryMovieDataAccessObject(samples),
        id ->
            samples.stream()
                .filter(movie -> movie.getId().equals(id))
                .findFirst()
                .orElseThrow(MovieNotFoundException::new));
  }

  /** Supplies the existing search input port connected to a caller-owned output boundary. */
  public SearchMovieInputBoundary search(SearchMovieOutputBoundary output) {
    return new SearchMovieInteractor(searches, output);
  }

  /** Supplies selected-movie details without changing the account-profile overview use case. */
  public MovieDetailsInputBoundary details(MovieDetailsOutputBoundary output) {
    return new MovieDetailsInteractor(details, output);
  }

  /** OUTPUT 1: returns a synchronous native-field JSON facade; call it off the Swing EDT. */
  public MovieJsonOutput jsonOutput() {
    return new MovieJsonService(this::search, this::details);
  }
}
