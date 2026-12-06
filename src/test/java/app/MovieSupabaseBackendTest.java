package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import entity.movie.Movie;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.mainpage_overview.MovieDataAccessException;

/**
 * Scenarios for public Supabase movie composition without changing authentication or preferences.
 */
class MovieSupabaseBackendTest {
  @TempDir Path directory;
  private HttpServer server;
  private URI base;
  private final AtomicInteger calls = new AtomicInteger();
  private final AtomicReference<String> apiKey = new AtomicReference<>();
  private final AtomicReference<String> path = new AtomicReference<>();
  private int status = 200;

  @BeforeEach
  void startMovieFunctionFixture() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/functions/v1/",
        exchange -> {
          calls.incrementAndGet();
          apiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
          path.set(exchange.getRequestURI().getPath());
          final byte[] body =
              (status == 200
                      ? "[{\"id\":42,\"name\":\"Minions\",\"releaseYear\":2015,\"itemTypeId\":15}]"
                      : "{\"error\":\"upstream_unavailable\"}")
                  .getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(status, body.length);
          try (java.io.OutputStream output = exchange.getResponseBody()) {
            output.write(body);
          }
        });
    server.start();
    base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
  }

  @AfterEach
  void stopMovieFunctionFixture() {
    server.stop(0);
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: isolated runtime settings and a class loader without public project configuration.
   *   <li>Action: resolve optional Supabase composition.
   *   <li>Output: no backend or files are created, retaining existing local development selection.
   * </ul>
   */
  @Test
  void missingPublicSettingsLeaveExistingDevelopmentSelectionAvailable() throws Exception {
    try (URLClassLoader loader = resource(null)) {
      assertTrue(MovieSupabaseBackend.fromConfiguration(Map.of(), settings(), loader).isEmpty());
    }
    assertFalse(Files.exists(directory.resolve("src")));
    assertEquals(0, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a complete environment override and an unreadable optional project file.
   *   <li>Action: compose search and execute through the existing JSON output interface.
   *   <li>Output: environment settings supply the public header and selected function path.
   * </ul>
   */
  @Test
  void completeEnvironmentOverridesBypassUnreadableOptionalFiles() throws Exception {
    Files.createDirectories(directory.resolve("src/main/resources/movie-supabase.properties"));
    final Properties system = settings();
    system.setProperty("movie.supabase.url", "https://unused.example");
    system.setProperty("movie.supabase.key", "jvm-key");
    try (URLClassLoader loader = resource(null)) {
      final MovieSupabaseBackend backend =
          MovieSupabaseBackend.fromConfiguration(
                  Map.of(
                      "SUPABASE_URL",
                      base.toString(),
                      "SUPABASE_PUBLISHABLE_KEY",
                      "environment-key",
                      "SUPABASE_MOVIE_FUNCTION",
                      "environment-movies"),
                  system,
                  loader)
              .orElseThrow();
      assertEquals(
          "Minions",
          backend
              .movies()
              .jsonOutput()
              .search("Minions")
              .getJSONArray("items")
              .getJSONObject(0)
              .getString("name"));
    }
    assertEquals("environment-key", apiKey.get());
    assertEquals("/functions/v1/environment-movies", path.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: public project settings bundled without any home or working-directory properties.
   *   <li>Action: compose the proxy and request a movie through the existing JSON facade.
   *   <li>Output: native movie fields are returned without a private provider credential.
   * </ul>
   */
  @Test
  void bundledPublicSettingsWorkWithoutRecipientConfiguration() throws Exception {
    try (URLClassLoader loader = resource(properties("bundled-key", "movie-api"))) {
      final MovieSupabaseBackend backend =
          MovieSupabaseBackend.fromConfiguration(Map.of(), new Properties(), loader).orElseThrow();
      assertEquals(
          42,
          backend
              .movies()
              .jsonOutput()
              .search("Minions")
              .getJSONArray("items")
              .getJSONObject(0)
              .getInt("id"));
    }
    assertEquals("bundled-key", apiKey.get());
    assertEquals("/functions/v1/movie-api", path.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a JVM URL and client key plus a different bundled configuration.
   *   <li>Action: resolve backend settings and execute search.
   *   <li>Output: JVM values take precedence and require no project-side file.
   * </ul>
   */
  @Test
  void jvmSettingsOverrideBundledSettings() throws Exception {
    final Properties system = settings();
    system.setProperty("movie.supabase.url", base.toString());
    system.setProperty("movie.supabase.key", "jvm-key");
    try (URLClassLoader loader =
        resource(
            "SUPABASE_URL=https://unused.example\n" + "SUPABASE_PUBLISHABLE_KEY=bundled-key\n")) {
      MovieSupabaseBackend.fromConfiguration(Map.of(), system, loader)
          .orElseThrow()
          .movies()
          .jsonOutput()
          .search("Minions");
    }
    assertEquals("jvm-key", apiKey.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: environment URL/key overrides and a custom function in bundled public settings.
   *   <li>Action: resolve the optional function independently and execute search.
   *   <li>Output: the custom function survives while the explicit project/client settings win.
   * </ul>
   */
  @Test
  void explicitConnectionRetainsTheBundledCustomFunction() throws Exception {
    try (URLClassLoader loader = resource(properties("bundled-key", "custom-movies"))) {
      MovieSupabaseBackend.fromConfiguration(
              Map.of(
                  "SUPABASE_URL", base.toString(), "SUPABASE_PUBLISHABLE_KEY", "environment-key"),
              settings(),
              loader)
          .orElseThrow()
          .movies()
          .jsonOutput()
          .search("Minions");
    }
    assertEquals("environment-key", apiKey.get());
    assertEquals("/functions/v1/custom-movies", path.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a complete explicit connection and an unreadable optional project file.
   *   <li>Action: resolve without an explicit function name and execute search.
   *   <li>Output: the default function remains usable without silently changing provider.
   * </ul>
   */
  @Test
  void completeConnectionCanUseDefaultFunctionWhenOptionalFilesAreUnreadable() throws Exception {
    Files.createDirectories(directory.resolve("src/main/resources/movie-supabase.properties"));
    try (URLClassLoader loader = resource(null)) {
      MovieSupabaseBackend.fromConfiguration(
              Map.of(
                  "SUPABASE_URL", base.toString(), "SUPABASE_PUBLISHABLE_KEY", "environment-key"),
              settings(),
              loader)
          .orElseThrow()
          .movies()
          .jsonOutput()
          .search("Minions");
    }
    assertEquals("/functions/v1/movie-api", path.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a Supabase function setting without any project URL or public client key.
   *   <li>Action: resolve this incomplete cloud configuration.
   *   <li>Output: a controlled failure prevents accidentally selecting the direct development API.
   * </ul>
   */
  @Test
  void functionOnlySettingsAreRejectedAsIncompleteConfiguration() throws Exception {
    try (URLClassLoader loader = resource(null)) {
      assertThrows(
          IllegalStateException.class,
          () ->
              MovieSupabaseBackend.fromConfiguration(
                  Map.of("SUPABASE_MOVIE_FUNCTION", "custom-movies"), settings(), loader));
    }
    assertEquals(0, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: project public settings over bundled defaults, including a blank project key.
   *   <li>Action: compose and search using the two merged public sources.
   *   <li>Output: the project function overrides defaults and the nonblank bundled key survives.
   * </ul>
   */
  @Test
  void projectSettingsOverrideDefaultsWithoutBlankingBundledValues() throws Exception {
    final Path file = directory.resolve("src/main/resources/movie-supabase.properties");
    Files.createDirectories(file.getParent());
    Files.writeString(file, "SUPABASE_MOVIE_FUNCTION=project-movies\nSUPABASE_PUBLISHABLE_KEY= \n");
    try (URLClassLoader loader = resource(properties("bundled-key", "bundled-movies"))) {
      MovieSupabaseBackend.fromConfiguration(Map.of(), settings(), loader)
          .orElseThrow()
          .movies()
          .jsonOutput()
          .search("Minions");
    }
    assertEquals("bundled-key", apiKey.get());
    assertEquals("/functions/v1/project-movies", path.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: an incomplete deployment containing only a project URL.
   *   <li>Action: resolve backend composition.
   *   <li>Output: a configuration failure occurs before HTTP instead of switching to direct DTDD.
   * </ul>
   */
  @Test
  void partialSettingsFailBeforeAnyProviderRequest() throws Exception {
    try (URLClassLoader loader = resource(null)) {
      assertThrows(
          IllegalStateException.class,
          () ->
              MovieSupabaseBackend.fromConfiguration(
                  Map.of("SUPABASE_URL", base.toString()), settings(), loader));
    }
    assertEquals(0, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a privileged server key accidentally supplied as public configuration.
   *   <li>Action: construct the client backend.
   *   <li>Output: validation rejects the secret before any network operation.
   * </ul>
   */
  @Test
  void administrativeKeysCannotConfigureTheDistributedClient() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new MovieSupabaseBackend(base, "sb_secret_synthetic", "movie-api"));
    assertEquals(0, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: malformed public properties with a synthetic private-looking value.
   *   <li>Action: parse the resource before configuring HTTP.
   *   <li>Output: the failure message does not echo its contents.
   * </ul>
   */
  @Test
  void malformedPublicSettingsDoNotEchoTheirContents() throws Exception {
    try (URLClassLoader loader = resource("SUPABASE_PUBLISHABLE_KEY=private-\\uZZZZ\n")) {
      final IllegalStateException failure =
          assertThrows(
              IllegalStateException.class,
              () -> MovieSupabaseBackend.fromConfiguration(Map.of(), settings(), loader));
      assertFalse(failure.getMessage().contains("private-"));
    }
    assertEquals(0, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: a configured Edge Function that returns a service failure.
   *   <li>Action: search through the composed movie output.
   *   <li>Output: the failure is reported after exactly one proxy request; no direct API fallback.
   * </ul>
   */
  @Test
  void configuredProxyFailureDoesNotFallBackToTheDirectApi() {
    status = 503;
    final MovieSupabaseBackend backend = new MovieSupabaseBackend(base, "public-key", "movie-api");
    assertThrows(
        MovieDataAccessException.class, () -> backend.movies().jsonOutput().search("Minions"));
    assertEquals(1, calls.get());
  }

  /**
   *
   *
   * <ul>
   *   <li>Input: the existing local account identity with no future cloud authentication session.
   *   <li>Action: create a saved-movie adapter and attempt a save through its application port.
   *   <li>Output: the write is rejected without HTTP or changes to account/preferences files.
   * </ul>
   */
  @Test
  void savedAdapterRequiresTheFutureLoginSessionBeforeSendingAnything() {
    final MovieSupabaseBackend backend = new MovieSupabaseBackend(base, "public-key", "movie-api");
    assertThrows(
        IllegalStateException.class,
        () ->
            backend
                .savedMovies(() -> "Alice", () -> null)
                .saveMovie(
                    "Alice", new Movie("42", "Minions", 2015, null, null, Double.NaN, "Movie")));
    assertEquals(0, calls.get());
  }

  private Properties settings() {
    final Properties settings = new Properties();
    settings.setProperty("user.dir", directory.toString());
    return settings;
  }

  private String properties(String key, String function) {
    return "SUPABASE_URL="
        + base
        + "\nSUPABASE_PUBLISHABLE_KEY="
        + key
        + "\nSUPABASE_MOVIE_FUNCTION="
        + function
        + "\n";
  }

  private URLClassLoader resource(String contents) throws Exception {
    final Path resource = Files.createTempDirectory(directory, "public-settings-");
    if (contents != null) {
      Files.writeString(resource.resolve("movie-supabase.properties"), contents);
    }
    return new URLClassLoader(new URL[] {resource.toUri().toURL()}, null);
  }
}
