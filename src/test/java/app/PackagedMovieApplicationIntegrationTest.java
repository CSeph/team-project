package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies the artifact a recipient receives rather than Maven's production class directory.
 *
 * <ul>
 *   <li>Input: Failsafe supplies the already-packaged application JAR.
 *   <li>Action: inspects its manifest and launches isolated, dependency-limited child JVMs.
 *   <li>Output: assertions prove packaging and optional bundled-credential behavior.
 * </ul>
 *
 * <p>SOLID: DIP exercises the public movie outputs without another production entry point. Pattern
 * role: integration fixture around the application's composition factory.
 */
class PackagedMovieApplicationIntegrationTest {
  @TempDir Path directory;

  /**
   * Covers receiving the application without an IDE or separately installed JSON dependency.
   *
   * <ul>
   *   <li>Input: the application JAR produced before Failsafe integration tests.
   *   <li>Action: reads its manifest and checks required production/dependency entries.
   *   <li>Output: the artifact names app.Main and contains its JSON implementation, not tests.
   * </ul>
   */
  @Test
  void packagedJarDeclaresMainAndIncludesItsJsonDependency() throws Exception {
    try (JarFile jar = new JarFile(applicationJar().toFile())) {
      assertNotNull(jar.getManifest(), "The packaged application needs a runnable manifest.");
      assertEquals(
          "app.Main", jar.getManifest().getMainAttributes().getValue(Attributes.Name.MAIN_CLASS));
      assertNotNull(jar.getJarEntry("app/Main.class"));
      assertNotNull(jar.getJarEntry("app/MovieApiFactory.class"));
      assertNotNull(jar.getJarEntry("org/json/JSONObject.class"));
      assertTrue(
          jar.getJarEntry("users.csv") == null,
          "Recipient artifacts must not package account CSV data.");
      assertTrue(
          jar.getJarEntry("saved_movies.csv") == null,
          "Recipient artifacts must not package another user's saved-movie CSV data.");
      assertTrue(
          jar.getJarEntry("app/PackagedMovieApplicationIntegrationTest.class") == null,
          "Application artifacts must not contain their integration-test classes.");
    }
  }

  /**
   * Covers a recipient who has neither API environment variables nor local credential files.
   *
   * <ul>
   *   <li>Input: a copied JAR containing public Supabase settings or a development credential.
   *   <li>Action: launches a child with a temporary home/workdir and no credential overrides.
   *   <li>Output: only the artifact supplies configuration; Supabase builds contain no DTDD key.
   * </ul>
   */
  @Test
  void copiedJarResolvesItsMovieBackendWithoutLocalRunSettings() throws Exception {
    assumeTrue(
        containsMovieConfiguration(applicationJar()),
        "This build has no movie configuration; structural packaging checks still apply.");
    runPackagedProbe("configuration");
  }

  /**
   * Covers the explicitly enabled real API workflow on a recipient-style copied artifact.
   *
   * <ul>
   *   <li>Input: DDD_LIVE_TEST=true and packaged public backend or development settings.
   *   <li>Action: the isolated child searches Minions and requests a selected item's details.
   *   <li>Output: valid matching native JSON proves the JAR works without local key settings.
   * </ul>
   */
  @Test
  void copiedJarCanSearchAndReadLiveMovieDetailsWithoutRecipientKey() throws Exception {
    assumeTrue(
        "true".equalsIgnoreCase(System.getenv("DDD_LIVE_TEST")),
        "Set DDD_LIVE_TEST=true to enable external API verification.");
    assumeTrue(
        containsMovieConfiguration(applicationJar()),
        "The recipient-style live check requires packaged movie configuration.");
    runPackagedProbe("live");
  }

  /**
   * Locates the packaged artifact selected by Maven rather than guessing a build directory.
   *
   * <ul>
   *   <li>Input: the movie.application.jar system property configured by Failsafe.
   *   <li>Action: validates that the configured path names an existing artifact.
   *   <li>Output: a canonical JAR path is returned to inspection and recipient-copy checks.
   * </ul>
   *
   * @return the packaged application JAR
   * @throws Exception if the configured artifact path cannot be resolved
   */
  private Path applicationJar() throws Exception {
    final String configured = System.getProperty("movie.application.jar");
    assertNotNull(configured, "Run this packaging test through Maven Failsafe after package.");
    final Path jar = Path.of(configured).toAbsolutePath().normalize();
    assertTrue(Files.isRegularFile(jar), "The packaged application JAR is unavailable.");
    return jar.toRealPath();
  }

  /**
   * Checks whether public backend or development configuration is packaged without logging values.
   *
   * <ul>
   *   <li>Input: the packaged artifact selected by the build.
   *   <li>Action: checks public Supabase settings before the legacy development resource.
   *   <li>Output: a boolean enables relevant checks without leaking a secret into test messages.
   * </ul>
   *
   * @param artifact packaged application path
   * @return whether the artifact contains a usable movie backend configuration
   * @throws Exception if the artifact cannot be inspected
   */
  private boolean containsMovieConfiguration(Path artifact) throws Exception {
    try (JarFile jar = new JarFile(artifact.toFile())) {
      final JarEntry publicSettings = jar.getJarEntry("movie-supabase.properties");
      if (publicSettings != null) {
        try (Reader input =
            new InputStreamReader(jar.getInputStream(publicSettings), StandardCharsets.UTF_8)) {
          final Properties settings = new Properties();
          settings.load(input);
          if (!settings.getProperty("SUPABASE_URL", "").isBlank()
              && !settings.getProperty("SUPABASE_PUBLISHABLE_KEY", "").isBlank()) {
            assertTrue(
                jar.getJarEntry("movie-api.properties") == null,
                "A Supabase distribution must not include the provider credential resource.");
            return true;
          }
        }
      }
      final JarEntry resource = jar.getJarEntry("movie-api.properties");
      if (resource == null) {
        return false;
      }
      try (Reader input =
          new InputStreamReader(jar.getInputStream(resource), StandardCharsets.UTF_8)) {
        final Properties settings = new Properties();
        settings.load(input);
        final String key = settings.getProperty("DDD_API_KEY");
        return key != null && !key.isBlank();
      }
    }
  }

  /**
   * Runs a test-only probe using the same isolated files a recipient would receive.
   *
   * <ul>
   *   <li>Input: the packaged JAR and a configuration-only or live verification mode.
   *   <li>Action: copies the JAR and launches Java with only that JAR and test probe classes.
   *   <li>Output: a bounded child exit status and redacted progress marker return to JUnit.
   * </ul>
   *
   * @param mode requested artifact verification scenario
   * @throws Exception if the isolated process or temporary files cannot be created
   */
  private void runPackagedProbe(String mode) throws Exception {
    final Path work = Files.createDirectory(directory.resolve("recipient workdir"));
    final Path home = Files.createDirectory(directory.resolve("recipient home"));
    final Path copiedJar = work.resolve("Movie Application.jar");
    Files.copy(applicationJar(), copiedJar);
    final Path testClasses =
        Path.of(
                PackagedMovieApplicationIntegrationTest.class
                    .getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI())
            .toRealPath();
    assertTrue(
        Files.isDirectory(testClasses), "The isolated probe needs its test class directory.");
    final String classpath = copiedJar + File.pathSeparator + testClasses;
    final Path output = directory.resolve("packaged-probe.log");
    final ProcessBuilder process =
        new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Djava.awt.headless=true",
            "-Duser.home=" + home,
            "-classpath",
            classpath,
            Probe.class.getName(),
            mode,
            copiedJar.toString());
    process.directory(work.toFile());
    process.redirectErrorStream(true);
    process.redirectOutput(output.toFile());
    for (String override :
        List.of(
            "DDD_API_KEY",
            "SUPABASE_URL",
            "SUPABASE_PUBLISHABLE_KEY",
            "SUPABASE_MOVIE_FUNCTION",
            "JAVA_TOOL_OPTIONS",
            "JDK_JAVA_OPTIONS",
            "_JAVA_OPTIONS",
            "CLASSPATH")) {
      process.environment().remove(override);
    }
    final Process child = process.start();
    final boolean finished = child.waitFor(45, TimeUnit.SECONDS);
    if (!finished) {
      child.destroyForcibly();
    }
    assertTrue(finished, "The packaged application probe exceeded its 45-second limit.");
    assertEquals(0, child.exitValue(), () -> "Packaged probe failed:\n" + readLog(output));
    assertTrue(readLog(output).contains("Packaged application probe passed."));
  }

  /**
   * Reads the probe's redacted output without hiding an I/O failure as a successful assertion.
   *
   * <ul>
   *   <li>Input: the temporary child log path.
   *   <li>Action: reads its already-redacted status output or reports a safe read failure.
   *   <li>Output: JUnit receives diagnostic context without any credential value.
   * </ul>
   *
   * @param output temporary probe log
   * @return redacted child output
   */
  private String readLog(Path output) {
    try {
      return Files.readString(output, StandardCharsets.UTF_8);
    } catch (java.io.IOException failure) {
      return "The packaged probe log could not be read.";
    }
  }

  /**
   * Test-only child process; it never starts a frame and has no JUnit runtime dependency.
   *
   * <ul>
   *   <li>Input: a copied application JAR and an isolated recipient scenario.
   *   <li>Action: validates class origins, credential isolation, and optional live JSON output.
   *   <li>Output: a fixed success marker or a redacted failure stage returns to the parent test.
   * </ul>
   */
  public static final class Probe {
    private Probe() {}

    /**
     * Executes the artifact check without allowing the test classpath to supply production code.
     *
     * <ul>
     *   <li>Input: mode and copied-JAR path from the parent test.
     *   <li>Action: verifies isolated configuration before optionally calling the official API.
     *   <li>Output: the process returns a redacted result and a zero or failing exit status.
     * </ul>
     *
     * @param args verification mode and expected application artifact
     */
    public static void main(String[] args) {
      String stage = "artifact isolation";
      try {
        final Path expected = Path.of(args[1]).toRealPath();
        checkOrigin(MovieApiFactory.class, expected);
        checkOrigin(org.json.JSONObject.class, expected);
        check(System.getenv("DDD_API_KEY") == null, "Unexpected environment credential.");
        check(System.getProperty("ddd.api.key") == null, "Unexpected JVM credential.");
        check(
            !Files.exists(Path.of("src/main/resources/movie-api.properties")),
            "Unexpected project credential file.");
        check(
            !Files.exists(
                Path.of(System.getProperty("user.home"), ".trigger-warning", "api.properties")),
            "Unexpected user credential file.");
        check(
            MovieApiFactory.configuredKey(System.getenv(), System.getProperties()) == null,
            "Runtime-only credential resolution must be empty.");
        stage = "bundled configuration";
        if (MovieSupabaseBackend.fromConfiguration().isPresent()) {
          check(
              MovieApiFactory.class.getResource("/movie-api.properties") == null,
              "A Supabase distribution must not contain a provider credential.");
        } else {
          final Properties bundled = new Properties();
          try (InputStream resource =
              MovieApiFactory.class.getResourceAsStream("/movie-api.properties")) {
            check(resource != null, "Missing movie configuration.");
            try (Reader input = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
              bundled.load(input);
            }
          }
          final String key = bundled.getProperty("DDD_API_KEY");
          check(key != null && !key.isBlank(), "Missing development credential value.");
          check(
              key.trim()
                  .equals(MovieApiFactory.resolveKey(System.getenv(), System.getProperties())),
              "The development artifact did not resolve its movie configuration.");
        }
        if ("live".equals(args[0])) {
          stage = "official API search";
          final interface_adapter.movie_api.MovieJsonOutput output =
              MovieApiFactory.fromConfiguration().jsonOutput();
          final org.json.JSONArray results = output.search("Minions").getJSONArray("items");
          check(!results.isEmpty(), "The live search returned no movie items.");
          final org.json.JSONObject selected = results.getJSONObject(0);
          final String id = selected.get("id").toString();
          stage = "official API details";
          final org.json.JSONObject details = output.details(id);
          check(id.equals(details.get("id").toString()), "The selected identity changed.");
          check(
              selected.getString("name").equals(details.getString("name")),
              "The selected movie name changed.");
          check(
              details.has("overview") && details.has("ratings"),
              "The selected metadata output is incomplete.");
        }
        System.out.println("Packaged application probe passed.");
      } catch (Throwable failure) {
        // Provider/JDK failures are deliberately not printed: they can contain sensitive context.
        System.err.println(
            "Packaged probe failed during "
                + stage
                + " ("
                + failure.getClass().getSimpleName()
                + ").");
        System.exit(1);
      }
    }

    /**
     * Proves a production or dependency class came from the copied artifact, not Maven output.
     *
     * <ul>
     *   <li>Input: the loaded class and expected recipient JAR.
     *   <li>Action: resolves its protection-domain code source to a canonical file path.
     *   <li>Output: a safe assertion rejects test-classpath production or dependency pollution.
     * </ul>
     *
     * @param type class whose origin is being verified
     * @param expected copied application JAR
     * @throws Exception if the class origin cannot be resolved
     */
    private static void checkOrigin(Class<?> type, Path expected) throws Exception {
      check(type.getProtectionDomain().getCodeSource() != null, "Missing class origin.");
      final Path origin =
          Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
      check(expected.equals(origin), "A required class did not come from the copied JAR.");
    }

    /**
     * Fails a probe condition using only a caller-authored, secret-free explanation.
     *
     * <ul>
     *   <li>Input: a condition derived from artifact checks and a constant safe explanation.
     *   <li>Action: rejects an invalid artifact or isolated-runtime condition.
     *   <li>Output: failure is converted to the redacted stage summary by the child entry point.
     * </ul>
     *
     * @param condition expected artifact/runtime invariant
     * @param message fixed secret-free failure explanation
     */
    private static void check(boolean condition, String message) {
      if (!condition) {
        throw new AssertionError(message);
      }
    }
  }
}
