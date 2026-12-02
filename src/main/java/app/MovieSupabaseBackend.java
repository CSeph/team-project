package app;

import data_access.account.SupabaseSavedMoviesDataAccessObject;
import data_access.movie.SupabaseMovieDataAccessObject;
import data_access.supabase.SupabaseHttpClient;
import interface_adapter.movie_api.MovieSessionSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Supplier;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/**
 * Composes the two movie-only Supabase adapters without replacing account or preference logic.
 *
 * <ul>
 *   <li>Input: maintainer-supplied public project settings and a teammate's authenticated session.
 *   <li>Action: supplies HTTP adapters behind the existing movie and saved-collection ports.
 *   <li>Output: MovieFeature and a future login composition receive reusable application ports.
 * </ul>
 *
 * <p>SOLID: DIP keeps Supabase outside movie business rules. Pattern: Factory composes Adapters.
 */
public final class MovieSupabaseBackend {
  private static final String RESOURCE = "movie-supabase.properties";
  private final SupabaseHttpClient http;
  private final String functionName;

  /**
   * Creates a backend using public connection settings, never an administrative or DTDD key.
   *
   * <ul>
   *   <li>Input: application composition supplies the project URL, publishable key, and function.
   *   <li>Action: configures a bounded HTTPS client with redirects disabled.
   *   <li>Output: callers can request movie retrieval and authenticated saved-movie adapters.
   * </ul>
   *
   * <p>SOLID: SRP limits composition to the movie features. Pattern: Factory.
   *
   * @param projectUrl the Supabase project's public root URL
   * @param publishableKey public client identifier, not a server secret
   * @param functionName deployed movie proxy function name
   */
  public MovieSupabaseBackend(URI projectUrl, String publishableKey, String functionName) {
    this(
        new SupabaseHttpClient(
            HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(8))
                .build(),
            projectUrl,
            publishableKey),
        functionName);
  }

  /**
   * Accepts the shared transport for deterministic integration tests and alternate composition.
   *
   * <ul>
   *   <li>Input: a configured Supabase HTTP adapter and an allowlisted function identifier.
   *   <li>Action: retains the transport without reading accounts or initiating network requests.
   *   <li>Output: both movie adapters share the same public project configuration.
   * </ul>
   *
   * <p>SOLID: DIP allows an injected transport. Pattern: Factory.
   *
   * @param http bounded Supabase transport
   * @param functionName deployed function identifier
   */
  public MovieSupabaseBackend(SupabaseHttpClient http, String functionName) {
    this.http = Objects.requireNonNull(http);
    if (functionName == null || !functionName.matches("[A-Za-z0-9_-]{1,64}")) {
      throw new IllegalArgumentException("Use a valid Supabase movie function name.");
    }
    this.functionName = functionName;
  }

  /**
   * Creates movie use cases that obtain provider data through the Edge Function.
   *
   * <ul>
   *   <li>Input: the backend's public project and function configuration.
   *   <li>Action: installs one proxy adapter behind both existing retrieval ports.
   *   <li>Output: the unchanged JSON output and metadata panel receive native provider fields.
   * </ul>
   *
   * <p>SOLID: OCP changes retrieval through interfaces. Pattern: Factory and Adapter.
   *
   * @return the movie feature's existing composition factory
   */
  public MovieApiFactory movies() {
    final SupabaseMovieDataAccessObject provider =
        new SupabaseMovieDataAccessObject(http, functionName);
    return new MovieApiFactory(provider, provider);
  }

  /**
   * Prepares cloud persistence for a teammate's future authenticated login implementation.
   *
   * <ul>
   *   <li>Input: existing application identity and a real Supabase session source from login.
   *   <li>Action: creates a saved-movie port which rejects missing or mismatched cloud sessions.
   *   <li>Output: composition can supply it to MovieFeature and the saved-profile decorator.
   * </ul>
   *
   * <p>SOLID: ISP requires only identity/session access, without changing login. Pattern: Factory.
   * Call persistence from a worker thread; this method does not enable or fabricate a login.
   *
   * @param currentUsername supplier from the existing account implementation
   * @param sessions authenticated session provider implemented by the account team
   * @return a cloud saved-movie persistence port; construction performs no network requests
   */
  public SavedMoviesDataAccessInterface savedMovies(
      Supplier<String> currentUsername, MovieSessionSource sessions) {
    return new SupabaseSavedMoviesDataAccessObject(http, currentUsername, sessions);
  }

  /**
   * Reads optional public connection settings supplied once by the application maintainer.
   *
   * <ul>
   *   <li>Input: environment, JVM properties, and bundled public project settings.
   *   <li>Action: chooses Supabase when configured, retaining existing local development otherwise.
   *   <li>Output: MovieApiFactory selects its movie provider before composing unchanged use cases.
   * </ul>
   *
   * <p>SOLID: SRP confines deployment selection to composition. Pattern: Factory.
   *
   * @return configured movie backend, or empty when no Supabase project has been supplied
   */
  public static Optional<MovieSupabaseBackend> fromConfiguration() {
    return fromConfiguration(
        System.getenv(), System.getProperties(), MovieSupabaseBackend.class.getClassLoader());
  }

  /**
   * Resolves public backend settings with an isolated resource source for tests.
   *
   * <ul>
   *   <li>Input: explicit settings and the application resource loader.
   *   <li>Action: applies environment, JVM, project-file, then bundled-property precedence.
   *   <li>Output: a validated backend or a controlled missing/invalid configuration error.
   * </ul>
   *
   * <p>SOLID: SRP keeps configuration IOExceptions outside use cases. Pattern: Factory. Partial
   * settings fail before HTTP. A complete explicit endpoint/key can use the default function when
   * optional files are unreadable; it never silently selects the direct API.
   *
   * @param environment deployment environment variables
   * @param system JVM settings and optional project working directory
   * @param resources class loader containing the public application configuration
   * @return configured movie backend or empty without any project URL or client key
   */
  static Optional<MovieSupabaseBackend> fromConfiguration(
      Map<String, String> environment, Properties system, ClassLoader resources) {
    final Properties bundled = new Properties();
    final boolean explicitConnection =
        setting("SUPABASE_URL", "movie.supabase.url", environment, system, bundled) != null
            && setting(
                    "SUPABASE_PUBLISHABLE_KEY", "movie.supabase.key", environment, system, bundled)
                != null;
    if (!explicitConnection
        || setting(
                "SUPABASE_MOVIE_FUNCTION", "movie.supabase.function", environment, system, bundled)
            == null) {
      try (InputStream input = resources.getResourceAsStream(RESOURCE)) {
        if (input != null) {
          try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            bundled.load(reader);
          }
        }
        final String directory = nonblank(system.getProperty("user.dir"));
        if (directory != null) {
          final Path file = Path.of(directory, "src", "main", "resources", RESOURCE);
          if (Files.exists(file)) {
            final Properties local = new Properties();
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
              local.load(reader);
            }
            for (String name : local.stringPropertyNames()) {
              if (nonblank(local.getProperty(name)) != null) {
                bundled.setProperty(name, local.getProperty(name));
              }
            }
          }
        }
      } catch (IOException | IllegalArgumentException exception) {
        if (!explicitConnection) {
          throw new IllegalStateException(
              "Cannot read the public Supabase movie settings.", exception);
        }
        bundled.clear();
      }
    }
    final String url = setting("SUPABASE_URL", "movie.supabase.url", environment, system, bundled);
    final String key =
        setting("SUPABASE_PUBLISHABLE_KEY", "movie.supabase.key", environment, system, bundled);
    final String function =
        setting("SUPABASE_MOVIE_FUNCTION", "movie.supabase.function", environment, system, bundled);
    if (url == null && key == null && function == null) {
      return Optional.empty();
    }
    if (url == null || key == null) {
      throw new IllegalStateException(
          "Configure both SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY for movie services.");
    }
    final URI project;
    try {
      project = URI.create(url);
    } catch (IllegalArgumentException exception) {
      throw new IllegalStateException("Use a valid Supabase project URL.");
    }
    return Optional.of(
        new MovieSupabaseBackend(project, key, function == null ? "movie-api" : function));
  }

  /**
   * Selects one nonblank public setting without exposing its value in diagnostics.
   *
   * <ul>
   *   <li>Input: the setting's environment/property names and public configuration sources.
   *   <li>Action: selects the first nonblank environment, JVM, or file value.
   *   <li>Output: composition receives a trimmed setting or null.
   * </ul>
   *
   * <p>SOLID: SRP centralizes configuration precedence. Pattern: Factory helper.
   *
   * @param name environment and properties-file key
   * @param property JVM property name
   * @param environment process environment
   * @param system JVM properties
   * @param file merged public file properties
   * @return selected setting, or null
   */
  private static String setting(
      String name,
      String property,
      Map<String, String> environment,
      Properties system,
      Properties file) {
    final String env = nonblank(environment.get(name));
    if (env != null) {
      return env;
    }
    final String jvm = nonblank(system.getProperty(property));
    return jvm != null ? jvm : nonblank(file.getProperty(name));
  }

  /**
   * Normalizes an optional configuration value.
   *
   * <ul>
   *   <li>Input: an environment, JVM, or file setting.
   *   <li>Action: trims surrounding whitespace and recognizes blank values.
   *   <li>Output: a usable setting or null returns to configuration selection.
   * </ul>
   *
   * <p>SOLID: SRP keeps normalization in composition. Pattern: Factory helper.
   *
   * @param value optional public setting
   * @return normalized value or null
   */
  private static String nonblank(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
