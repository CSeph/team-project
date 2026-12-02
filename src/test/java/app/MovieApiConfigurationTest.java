package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Credential precedence using temporary local files and isolated synthetic bundled resources. */
class MovieApiConfigurationTest {
  @TempDir Path home;

  /**
   * Checks behavior with all four credential sources configured.
   *
   * <ul>
   *   <li>Input: environment, JVM, project-file, and home-file credentials.
   *   <li>Action: resolve configuration with a padded environment key.
   *   <li>Output: the trimmed environment value wins over JVM and file settings.
   * </ul>
   */
  @Test
  void environmentKeyOverridesJvmAndBothLocalFiles() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    projectFile("DDD_API_KEY=project-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", "property-key");
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "  environment-key  "), system));
  }

  /**
   * Checks behavior with a JVM credential and two different local-file credentials.
   *
   * <ul>
   *   <li>Input: different JVM, project-file, and home-file credentials.
   *   <li>Action: resolve configuration without an environment variable.
   *   <li>Output: the trimmed JVM value is selected.
   * </ul>
   */
  @Test
  void systemPropertyOverridesBothLocalFilesWhenEnvironmentIsUnset() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    projectFile("DDD_API_KEY=project-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", "  property-key  ");
    assertEquals("property-key", MovieApiFactory.configuredKey(Map.of(), system));
  }

  /**
   * Checks behavior with a private properties file containing a padded key.
   *
   * <ul>
   *   <li>Input: a private properties file containing a padded key.
   *   <li>Action: resolve with empty environment and no credential JVM option.
   *   <li>Output: the trimmed local-file value configures the API.
   * </ul>
   */
  @Test
  void homeConfigurationWorksWithoutAnyEnvironmentOrVmArguments() throws Exception {
    localFile("# Device-local settings\nDDD_API_KEY=  file-key  \n");
    assertEquals("file-key", MovieApiFactory.configuredKey(Map.of(), settings()));
  }

  /**
   * Checks behavior with a user-home path containing spaces and Unicode plus an unrelated working
   * directory.
   *
   * <ul>
   *   <li>Input: a user-home path containing spaces and Unicode plus an unrelated working
   *       directory.
   *   <li>Action: resolve the private file beneath that home.
   *   <li>Output: the configured home is used without depending on the project directory.
   * </ul>
   */
  @Test
  void homeConfigurationWorksFromAnUnrelatedWorkingDirectory() throws Exception {
    final Path nestedHome = home.resolve("a home with spaces 用户");
    Files.createDirectories(nestedHome.resolve(".trigger-warning"));
    Files.writeString(
        nestedHome.resolve(".trigger-warning/api.properties"), "DDD_API_KEY=portable-local-key\n");
    final Properties system = settings();
    system.setProperty("user.home", nestedHome.toString());
    system.setProperty("user.dir", home.resolve("unrelated-project").toString());
    assertEquals("portable-local-key", MovieApiFactory.configuredKey(Map.of(), system));
  }

  /**
   * Checks behavior with different credentials in the project and home files.
   *
   * <ul>
   *   <li>Input: a padded project credential and a different home credential.
   *   <li>Action: resolve configuration without environment or JVM overrides.
   *   <li>Output: the trimmed project value takes precedence over the home value.
   * </ul>
   */
  @Test
  void projectConfigurationOverridesHomeConfiguration() throws Exception {
    localFile("DDD_API_KEY=home-key\n");
    projectFile("DDD_API_KEY=  project-key  \n");
    assertEquals("project-key", MovieApiFactory.configuredKey(Map.of(), settings()));
  }

  /**
   * Checks behavior with a project credential when no user-home property is available.
   *
   * <ul>
   *   <li>Input: an isolated project file and a missing user.home property.
   *   <li>Action: resolve configuration from the supplied project working directory.
   *   <li>Output: the project credential works without creating a home settings directory.
   * </ul>
   */
  @Test
  void projectConfigurationWorksWithoutUserHome() throws Exception {
    projectFile("DDD_API_KEY=project-key\n");
    final Properties system = settings();
    system.remove("user.home");
    assertEquals("project-key", MovieApiFactory.configuredKey(Map.of(), system));
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
  }

  /**
   * Checks behavior with a missing or blank working-directory property.
   *
   * <ul>
   *   <li>Input: a home credential, a project credential, and no usable user.dir property.
   *   <li>Action: resolve first with a home property and then without either location.
   *   <li>Output: home supplies the key; absent locations return null without using the real
   *       project.
   * </ul>
   *
   * @param directory absent or whitespace working-directory property supplied by the fixture
   */
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\t"})
  void missingWorkingDirectoryStillAllowsHomeConfiguration(String directory) throws Exception {
    localFile("DDD_API_KEY=home-key\n");
    projectFile("DDD_API_KEY=project-key\n");
    final Properties system = settings();
    if (directory == null) {
      system.remove("user.dir");
    } else {
      system.setProperty("user.dir", directory);
    }
    assertEquals("home-key", MovieApiFactory.configuredKey(Map.of(), system));
    system.remove("user.home");
    assertNull(MovieApiFactory.configuredKey(Map.of(), system));
  }

  /**
   * Checks behavior with a project file that has no usable credential.
   *
   * <ul>
   *   <li>Input: an empty, unrelated, or blank-key project file and a valid home file.
   *   <li>Action: resolve configuration with and without the home fallback.
   *   <li>Output: home supplies the key when available; an unedited project template supplies none.
   * </ul>
   *
   * @param contents project properties with no usable key supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {"", "# Local template\nDDD_API_KEY=\n", "unrelated=value\n", "DDD_API_KEY=   \n"})
  void emptyOrMissingProjectKeyFallsBackToHomeConfiguration(String contents) throws Exception {
    localFile("DDD_API_KEY=home-key\n");
    projectFile(contents);
    final Properties system = settings();
    assertEquals("home-key", MovieApiFactory.configuredKey(Map.of(), system));
    system.remove("user.home");
    assertNull(MovieApiFactory.configuredKey(Map.of(), system));
  }

  /**
   * Checks behavior with empty or whitespace environment and JVM values and both local files.
   *
   * <ul>
   *   <li>Input: blank environment and JVM values plus valid project and home credentials.
   *   <li>Action: resolve each blank override variant before and after removing the project file.
   *   <li>Output: project and home credentials remain usable in the documented order.
   * </ul>
   *
   * @param blank blank runtime override supplied by the parameterized fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\t"})
  void blankRuntimeValuesAllowBothLocalConfigurationSources(String blank) throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    projectFile("DDD_API_KEY=project-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", blank);
    assertEquals(
        "project-key", MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", blank), system));
    Files.delete(projectFile());
    assertEquals("file-key", MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", blank), system));
  }

  /**
   * Checks behavior with a temporary home with no credential file and no runtime key.
   *
   * <ul>
   *   <li>Input: a temporary home with no credential file and no runtime key.
   *   <li>Action: resolve the runtime configuration.
   *   <li>Output: no key is returned and no settings directory is created.
   * </ul>
   */
  @Test
  void missingConfigurationReturnsNoKeyWithoutCreatingAnyFile() {
    assertNull(MovieApiFactory.configuredKey(Map.of(), settings()));
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
    assertFalse(Files.exists(home.resolve("project")));
  }

  /**
   * Checks behavior with an environment map using the key value as its variable name.
   *
   * <ul>
   *   <li>Input: an environment map using the key value as its variable name.
   *   <li>Action: resolve without the required DDD_API_KEY variable.
   *   <li>Output: the mistaken variable does not enable the API.
   * </ul>
   */
  @Test
  void literalEnvironmentVariableNameDoesNotConfigureTheApi() {
    assertNull(MovieApiFactory.configuredKey(Map.of("literal-key", "literal-key"), settings()));
  }

  /**
   * Checks behavior with a properties file containing unrelated settings and a blank key.
   *
   * <ul>
   *   <li>Input: a properties file containing unrelated settings and a blank key.
   *   <li>Action: resolve local configuration.
   *   <li>Output: neither unrelated settings nor blank text becomes a credential.
   * </ul>
   */
  @Test
  void unrelatedOrEmptyPropertiesDoNotBecomeCredentials() throws Exception {
    localFile("unrelated=value\nDDD_API_KEY=   \n");
    assertNull(MovieApiFactory.configuredKey(Map.of(), settings()));
  }

  /**
   * Checks behavior with an explicit credential and unreadable project and home files.
   *
   * <ul>
   *   <li>Input: an environment or JVM key and directories occupying both configuration-file paths.
   *   <li>Action: resolve configuration.
   *   <li>Output: the explicit override succeeds without reading either unusable file.
   * </ul>
   *
   * @param source explicit credential source supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"environment", "jvm"})
  void explicitOverridesBypassUnreadableLocalFiles(String source) throws Exception {
    Files.createDirectories(home.resolve(".trigger-warning/api.properties"));
    Files.createDirectories(projectFile());
    final Properties system = settings();
    final Map<String, String> environment;
    if ("environment".equals(source)) {
      environment = Map.of("DDD_API_KEY", "override-key");
    } else {
      environment = Map.of();
      system.setProperty("ddd.api.key", "override-key");
    }
    assertEquals("override-key", MovieApiFactory.configuredKey(environment, system));
  }

  /**
   * Checks behavior with a directory occupying the project credential-file path.
   *
   * <ul>
   *   <li>Input: an unreadable project file and a different, usable home credential.
   *   <li>Action: resolve without explicit overrides.
   *   <li>Output: the project IOException becomes an actionable failure instead of using home.
   * </ul>
   */
  @Test
  void unreadableProjectConfigurationFailsInsteadOfSilentlyUsingHome() throws Exception {
    localFile("DDD_API_KEY=home-key\n");
    Files.createDirectories(projectFile());
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertTrue(failure.getCause() instanceof IOException);
    assertTrue(failure.getMessage().contains("DDD_API_KEY"));
    assertTrue(failure.getMessage().contains(projectFile().toString()));
    assertFalse(failure.getMessage().contains("home-key"));
  }

  /**
   * Checks behavior with malformed project properties and an otherwise usable home file.
   *
   * <ul>
   *   <li>Input: a project credential with an invalid Unicode escape and a valid home credential.
   *   <li>Action: resolve without environment or JVM overrides.
   *   <li>Output: the project failure is reported without exposing its contents or using home.
   * </ul>
   */
  @Test
  void malformedProjectConfigurationFailsWithoutExposingItsContents() throws Exception {
    localFile("DDD_API_KEY=home-key\n");
    projectFile("DDD_API_KEY=private-project-key-\\uZZZZ\n");
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertTrue(failure.getCause() instanceof IllegalArgumentException);
    assertTrue(failure.getMessage().contains(projectFile().toString()));
    assertFalse(failure.getMessage().contains("private-project-key"));
    assertFalse(failure.getMessage().contains("home-key"));
  }

  /**
   * Checks behavior with a directory where the private properties file should be.
   *
   * <ul>
   *   <li>Input: a directory where the private properties file should be.
   *   <li>Action: attempt local credential resolution.
   *   <li>Output: an actionable configuration error identifies the setting and file path.
   * </ul>
   */
  @Test
  void anUnreadableConfigurationHasAnActionableFailure() throws Exception {
    Files.createDirectories(home.resolve(".trigger-warning/api.properties"));
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertTrue(failure.getMessage().contains("DDD_API_KEY"));
    assertTrue(failure.getMessage().contains("api.properties"));
  }

  /**
   * Checks behavior with a private properties fixture with an invalid Unicode escape.
   *
   * <ul>
   *   <li>Input: a private properties fixture with an invalid Unicode escape.
   *   <li>Action: attempt credential resolution.
   *   <li>Output: a configuration failure is reported without echoing the secret-like contents.
   * </ul>
   */
  @Test
  void malformedPropertiesFailWithoutEchoingTheirContents() throws Exception {
    localFile("DDD_API_KEY=private-key-\\uZZZZ\n");
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertFalse(failure.getMessage().contains("private-key"));
  }

  /**
   * Checks behavior with no user-home property with either a valid environment key or no key.
   *
   * <ul>
   *   <li>Input: no user-home property with either a valid environment key or no key.
   *   <li>Action: resolve both configurations.
   *   <li>Output: the environment key works and the missing-key case returns null.
   * </ul>
   */
  @Test
  void anUnavailableHomeDoesNotPreventEnvironmentConfiguration() {
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "environment-key"), new Properties()));
    assertNull(MovieApiFactory.configuredKey(Map.of(), new Properties()));
  }

  /**
   * Checks behavior with no runtime key, local properties file, or packaged credential.
   *
   * <ul>
   *   <li>Input: empty runtime settings and an isolated classloader with no credential resource.
   *   <li>Action: resolve with and without temporary home and working-directory properties.
   *   <li>Output: no key is returned and no local configuration directory is created.
   * </ul>
   */
  @Test
  void missingRuntimeAndBundledCredentialsReturnNoKey() throws Exception {
    try (URLClassLoader loader = bundle(null)) {
      assertNull(MovieApiFactory.resolveKey(Map.of(), new Properties(), loader));
      assertNull(MovieApiFactory.resolveKey(Map.of(), settings(), loader));
    }
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
    assertFalse(Files.exists(home.resolve("project")));
  }

  /**
   * Checks behavior with different credentials in every runtime, local, and bundled source.
   *
   * <ul>
   *   <li>Input: environment, JVM, project-file, home-file, and synthetic packaged credentials.
   *   <li>Action: resolve after removing each higher-priority source.
   *   <li>Output: explicit overrides win before the bundled value supplies the final fallback.
   * </ul>
   */
  @Test
  void runtimeAndLocalCredentialsOverrideBundledCredentialsInOrder() throws Exception {
    final Properties system = settings();
    system.setProperty("ddd.api.key", "property-key");
    projectFile("DDD_API_KEY=project-key\n");
    localFile("DDD_API_KEY=home-key\n");
    try (URLClassLoader loader = bundle("DDD_API_KEY=bundled-test-key\n")) {
      assertEquals(
          "environment-key",
          MovieApiFactory.resolveKey(Map.of("DDD_API_KEY", "environment-key"), system, loader));
      assertEquals("property-key", MovieApiFactory.resolveKey(Map.of(), system, loader));
      system.remove("ddd.api.key");
      assertEquals("project-key", MovieApiFactory.resolveKey(Map.of(), system, loader));
      Files.delete(projectFile());
      assertEquals("home-key", MovieApiFactory.resolveKey(Map.of(), system, loader));
      Files.delete(home.resolve(".trigger-warning/api.properties"));
      assertEquals("bundled-test-key", MovieApiFactory.resolveKey(Map.of(), system, loader));
    }
  }

  /**
   * Checks behavior with empty local credentials and a packaged fallback.
   *
   * <ul>
   *   <li>Input: project and home files with empty keys plus a synthetic bundled credential.
   *   <li>Action: resolve without environment or JVM overrides.
   *   <li>Output: blank local values allow the packaged key to configure the application.
   * </ul>
   */
  @Test
  void emptyLocalConfigurationUsesBundledFallback() throws Exception {
    localFile("DDD_API_KEY=   \n");
    projectFile("DDD_API_KEY=\n");
    try (URLClassLoader loader = bundle("DDD_API_KEY=bundled-test-key\n")) {
      assertEquals("bundled-test-key", MovieApiFactory.resolveKey(Map.of(), settings(), loader));
    }
  }

  /**
   * Checks behavior when a recipient has a packaged credential and no local setup.
   *
   * <ul>
   *   <li>Input: a synthetic UTF-8 resource with a padded key and no runtime location properties.
   *   <li>Action: resolve with no environment, JVM, project, or home configuration.
   *   <li>Output: the trimmed bundled key is available without creating any local settings.
   * </ul>
   */
  @Test
  void bundledCredentialWorksWithoutHomeOrWorkingDirectory() throws Exception {
    try (URLClassLoader loader = bundle("# Clé locale 用户\nDDD_API_KEY=  bundled-test-key  \n")) {
      assertEquals(
          "bundled-test-key", MovieApiFactory.resolveKey(Map.of(), new Properties(), loader));
    }
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
    assertFalse(Files.exists(home.resolve("project")));
  }

  /**
   * Checks behavior with an empty or unrelated packaged configuration resource.
   *
   * <ul>
   *   <li>Input: an isolated resource containing no nonblank DDD_API_KEY value.
   *   <li>Action: resolve with no runtime or local credentials.
   *   <li>Output: blank text and unrelated properties do not become an API credential.
   * </ul>
   *
   * @param contents empty, unrelated, or blank-key bundled properties supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"", "unrelated=value\n", "DDD_API_KEY=\n", "DDD_API_KEY=   \n"})
  void blankOrMissingBundledKeyReturnsNoCredential(String contents) throws Exception {
    try (URLClassLoader loader = bundle(contents)) {
      assertNull(MovieApiFactory.resolveKey(Map.of(), new Properties(), loader));
    }
  }

  /**
   * Checks behavior with malformed packaged properties.
   *
   * <ul>
   *   <li>Input: an isolated bundled key containing an invalid Unicode escape.
   *   <li>Action: resolve after finding no runtime or local credential.
   *   <li>Output: the configuration failure does not expose the resource's synthetic key text.
   * </ul>
   */
  @Test
  void malformedBundledPropertiesFailWithoutExposingTheirContents() throws Exception {
    try (URLClassLoader loader = bundle("DDD_API_KEY=private-bundle-key-\\uZZZZ\n")) {
      final IllegalStateException failure =
          assertThrows(
              IllegalStateException.class,
              () -> MovieApiFactory.resolveKey(Map.of(), new Properties(), loader));
      assertTrue(failure.getCause() instanceof IllegalArgumentException);
      assertFalse(failure.getMessage().contains("private-bundle-key"));
    }
  }

  /**
   * Checks behavior when a packaged resource cannot be read.
   *
   * <ul>
   *   <li>Input: an isolated classloader whose resource stream throws IOException.
   *   <li>Action: resolve without higher-priority credentials.
   *   <li>Output: a controlled configuration failure retains its IO cause without echoing it.
   * </ul>
   */
  @Test
  void unreadableBundledResourceReportsConfigurationFailure() {
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class,
            () -> MovieApiFactory.resolveKey(Map.of(), new Properties(), unreadableBundle()));
    assertTrue(failure.getCause() instanceof IOException);
    assertFalse(failure.getMessage().contains("synthetic-read-failure"));
  }

  /**
   * Checks behavior with an explicit credential and an unreadable packaged fallback.
   *
   * <ul>
   *   <li>Input: one runtime or local override and a resource stream that cannot be read.
   *   <li>Action: resolve through each supported override source.
   *   <li>Output: the override wins without opening or reading the bundled configuration.
   * </ul>
   *
   * @param source environment, JVM, project, or home override supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"environment", "jvm", "project", "home"})
  void runtimeAndLocalOverridesBypassUnreadableBundledConfiguration(String source)
      throws Exception {
    final Properties system = settings();
    Map<String, String> environment = Map.of();
    switch (source) {
      case "environment":
        environment = Map.of("DDD_API_KEY", "override-key");
        break;
      case "jvm":
        system.setProperty("ddd.api.key", "override-key");
        break;
      case "project":
        projectFile("DDD_API_KEY=override-key\n");
        break;
      default:
        localFile("DDD_API_KEY=override-key\n");
    }
    assertEquals(
        "override-key", MovieApiFactory.resolveKey(environment, system, unreadableBundle()));
  }

  private Properties settings() {
    final Properties system = new Properties();
    system.setProperty("user.home", home.toString());
    system.setProperty("user.dir", home.resolve("project").toString());
    return system;
  }

  private Path projectFile() {
    return home.resolve("project/src/main/resources/movie-api.properties");
  }

  private void projectFile(String contents) throws IOException {
    Files.createDirectories(projectFile().getParent());
    Files.writeString(projectFile(), contents);
  }

  private void localFile(String contents) throws IOException {
    Files.createDirectories(home.resolve(".trigger-warning"));
    Files.writeString(home.resolve(".trigger-warning/api.properties"), contents);
  }

  private URLClassLoader bundle(String contents) throws IOException {
    final Path directory = Files.createTempDirectory(home, "bundled-resources-");
    if (contents != null) {
      Files.writeString(directory.resolve("movie-api.properties"), contents);
    }
    return new URLClassLoader(new URL[] {directory.toUri().toURL()}, null);
  }

  private ClassLoader unreadableBundle() {
    return new ClassLoader(null) {
      @Override
      public InputStream getResourceAsStream(String name) {
        return new InputStream() {
          @Override
          public int read() throws IOException {
            throw new IOException("synthetic-read-failure");
          }
        };
      }
    };
  }
}
