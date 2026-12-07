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

/**
 * MovieApiFactory coordinates movie-provider ports and runtime configuration.
 *
 * <ul>
 *   <li>Input: movie-provider ports and runtime configuration.
 *   <li>Action: serves its composition root responsibility through movie boundaries.
 *   <li>Output: results return to the calling movie component.
 * </ul>
 *
 * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
 */
public final class MovieApiFactory {
  private final SearchMovieDataAccessInterface searches;
  private final MovieDetailsDataAccessInterface details;

  /**
   * Retains interchangeable search and details providers.
   *
   * <ul>
   *   <li>Input: ports supplied by the application or test composition.
   *   <li>Action: retains interchangeable search and details providers.
   *   <li>Output: factory methods creating the existing movie use cases.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param searches searches supplied by the caller for this operation
   * @param details details supplied by the caller for this operation
   */
  public MovieApiFactory(
      SearchMovieDataAccessInterface searches, MovieDetailsDataAccessInterface details) {
    this.searches = Objects.requireNonNull(searches);
    this.details = Objects.requireNonNull(details);
  }

  /**
   * Builds a live provider from the explicit environment key.
   *
   * <ul>
   *   <li>Input: DDD_API_KEY supplied by the run configuration.
   *   <li>Action: builds a live provider from the explicit environment key.
   *   <li>Output: the application composition root.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @return result supplied to the application composition root
   */
  public static MovieApiFactory fromEnvironment() {
    final String key = System.getenv("DDD_API_KEY");
    if (key == null || key.isBlank()) {
      throw new IllegalStateException("Set DDD_API_KEY to use the live movie API.");
    }
    return usingKey(key.trim());
  }

  /**
   * Selects the configured Supabase movie proxy or the existing direct development provider.
   *
   * <ul>
   *   <li>Input: public Supabase connection settings or the existing development key settings.
   *   <li>Action: selects a configured proxy first; proxy failures never fall back to direct DTDD.
   *   <li>Output: the application composition root.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @return result supplied to the application composition root
   */
  public static MovieApiFactory fromConfiguration() {
    return MovieSupabaseBackend.fromConfiguration()
        .map(MovieSupabaseBackend::movies)
        .orElseGet(() -> usingKey(resolveKey(System.getenv(), System.getProperties())));
  }

  /**
   * Resolves optional runtime overrides before the application's bundled credential.
   *
   * <ul>
   *   <li>Input: environment, JVM, local files, and the packaged application resource.
   *   <li>Action: uses explicit settings first and the bundled key when none are supplied.
   *   <li>Output: live provider construction.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param environment environment supplied by the caller for this operation
   * @param system system supplied by the caller for this operation
   * @return result supplied to live provider construction
   */
  static String resolveKey(Map<String, String> environment, Properties system) {
    return resolveKey(environment, system, MovieApiFactory.class.getClassLoader());
  }

  /**
   * Selects a credential using an explicit application-resource loader.
   *
   * <ul>
   *   <li>Input: the factory supplies runtime settings and its application class loader.
   *   <li>Action: honors overrides before reading the build-time key from the application JAR.
   *   <li>Output: provider construction receives a key without requiring files on a user's device.
   * </ul>
   *
   * <p>SOLID: SRP keeps deployment configuration outside movie business rules. Pattern: Factory.
   * Resource IOExceptions and malformed properties become configuration failures; these are
   * distinct from provider HTTP errors. A separate loader permits isolated credential tests.
   *
   * @param environment environment supplied by application composition
   * @param system JVM and local-path settings supplied by application composition
   * @param resources class loader containing the packaged configuration resource
   * @return trimmed runtime or bundled key, or null when neither is supplied
   */
  static String resolveKey(
      Map<String, String> environment, Properties system, ClassLoader resources) {
    final String configured = configuredKey(environment, system);
    if (configured != null) {
      return configured;
    }
    try (InputStream input = resources.getResourceAsStream("movie-api.properties")) {
      if (input == null) {
        return null;
      }
      final Properties bundled = new Properties();
      try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
        bundled.load(reader);
      }
      return nonblank(bundled.getProperty("DDD_API_KEY"));
    } catch (IOException | IllegalArgumentException exception) {
      throw new IllegalStateException(
          "Cannot read the bundled movie API configuration. "
              + "Set DDD_API_KEY or rebuild the application.",
          exception);
    }
  }

  /**
   * Resolves environment, JVM, project-local, then user-home settings.
   *
   * <ul>
   *   <li>Input: run settings, project working directory, and user-home properties.
   *   <li>Action: checks explicit overrides before project-local and user-home files.
   *   <li>Output: the factory key-resolution step.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory. Local
   * file-read IOExceptions become an actionable configuration failure before any API call; they are
   * distinct from an HTTP authentication rejection returned by the provider.
   *
   * @param environment environment supplied by the caller for this operation
   * @param system system supplied by the caller for this operation
   * @return result supplied to the factory key-resolution step
   */
  static String configuredKey(Map<String, String> environment, Properties system) {
    final String environmentKey = nonblank(environment.get("DDD_API_KEY"));
    if (environmentKey != null) {
      return environmentKey;
    }
    final String propertyKey = nonblank(system.getProperty("ddd.api.key"));
    if (propertyKey != null) {
      return propertyKey;
    }
    final String directory = nonblank(system.getProperty("user.dir"));
    if (directory != null) {
      final String projectKey =
          readKey(Path.of(directory, "src", "main", "resources", "movie-api.properties"));
      if (projectKey != null) {
        return projectKey;
      }
    }
    final String home = nonblank(system.getProperty("user.home"));
    return home == null ? null : readKey(Path.of(home, ".trigger-warning", "api.properties"));
  }

  /**
   * Reads one optional local properties file without loading credentials from the classpath.
   *
   * <ul>
   *   <li>Input: configuration precedence supplies a project-local or user-home file path.
   *   <li>Action: reads and trims DDD_API_KEY; translates unreadable or malformed file failures.
   *   <li>Output: the resolver receives a key, null for missing/blank settings, or a safe failure.
   * </ul>
   *
   * <p>SOLID: SRP shares file parsing without changing provider logic. Pattern: Factory helper.
   * File-read IOExceptions remain configuration failures, distinct from an API HTTP rejection.
   *
   * @param file local configuration path supplied by the resolver
   * @return trimmed credential or null when the file or its key is absent
   */
  private static String readKey(Path file) {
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

  /**
   * Normalizes a configured text value.
   *
   * <ul>
   *   <li>Input: a candidate configuration value.
   *   <li>Action: normalizes a configured text value.
   *   <li>Output: configuration precedence decisions.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param value value supplied by the caller for this operation
   * @return result supplied to configuration precedence decisions
   */
  private static String nonblank(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  /**
   * Constructs the bounded live HTTP adapter.
   *
   * <ul>
   *   <li>Input: the resolved API credential.
   *   <li>Action: constructs the bounded live HTTP adapter.
   *   <li>Output: search and details factories through application ports.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param key key supplied by the caller for this operation
   * @return result supplied to search and details factories through application ports
   */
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

  /**
   * Constructs an explicitly selected offline provider.
   *
   * <ul>
   *   <li>Input: the existing sample movie catalogue.
   *   <li>Action: constructs an explicitly selected offline provider.
   *   <li>Output: offline demos and deterministic tests.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @return result supplied to offline demos and deterministic tests
   */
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

  /**
   * Creates the existing search use case.
   *
   * <ul>
   *   <li>Input: a caller-owned search output boundary.
   *   <li>Action: creates the existing search use case.
   *   <li>Output: the caller through the search input boundary.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param output output supplied by the caller for this operation
   * @return result supplied to the caller through the search input boundary
   */
  public SearchMovieInputBoundary search(SearchMovieOutputBoundary output) {
    return new SearchMovieInteractor(searches, output);
  }

  /**
   * Creates the selected-details use case.
   *
   * <ul>
   *   <li>Input: a caller-owned details output boundary.
   *   <li>Action: creates the selected-details use case.
   *   <li>Output: the caller through the details input boundary.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @param output output supplied by the caller for this operation
   * @return result supplied to the caller through the details input boundary
   */
  public MovieDetailsInputBoundary details(MovieDetailsOutputBoundary output) {
    return new MovieDetailsInteractor(details, output);
  }

  /**
   * Shares the movie-details source that already loads Does the Dog Die reports for this app.
   *
   * <p>The trigger timeline reuses it so provider reports come from the same, working backend as
   * the details page instead of a second, separately configured client.
   *
   * @return the details data source chosen by this factory
   */
  public MovieDetailsDataAccessInterface detailsSource() {
    return details;
  }

  /**
   * Exposes native-field JSON using the same two movie use cases.
   *
   * <ul>
   *   <li>Input: the factory provider ports.
   *   <li>Action: exposes native-field JSON using the same two movie use cases.
   *   <li>Output: teammates through MovieJsonOutput.
   * </ul>
   *
   * <p>SOLID: DIP keeps transport selection outside application rules. Pattern: Factory.
   *
   * @return result supplied to teammates through MovieJsonOutput
   */
  public MovieJsonOutput jsonOutput() {
    return new MovieJsonService(this::search, this::details);
  }
}
