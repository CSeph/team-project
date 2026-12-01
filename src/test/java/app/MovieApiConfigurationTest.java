package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Private runtime credential resolution without publishing or packaging a shared API key. */
class MovieApiConfigurationTest {
  @TempDir Path home;

  /**
   * Checks behavior with all three credential sources configured.
   *
   * <ul>
   *   <li>Input: all three credential sources configured.
   *   <li>Action: resolve configuration with a padded environment key.
   *   <li>Output: the trimmed environment value wins over JVM and file settings.
   * </ul>
   */
  @Test
  void environmentKeyOverridesSystemPropertyAndLocalFile() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", "property-key");
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "  environment-key  "), system));
  }

  /**
   * Checks behavior with a JVM credential and a different local-file credential.
   *
   * <ul>
   *   <li>Input: a JVM credential and a different local-file credential.
   *   <li>Action: resolve configuration without an environment variable.
   *   <li>Output: the trimmed JVM value is selected.
   * </ul>
   */
  @Test
  void systemPropertyWorksWhenEnvironmentIsUnset() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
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
  void localConfigurationWorksWithoutAnyEnvironmentOrVmArguments() throws Exception {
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
  void localConfigurationUsesUserHomeInsteadOfTheWorkingDirectory() throws Exception {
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
   * Checks behavior with empty or whitespace environment and JVM values with a valid local file.
   *
   * <ul>
   *   <li>Input: empty or whitespace environment and JVM values with a valid local file.
   *   <li>Action: resolve each blank runtime variant.
   *   <li>Output: the local key remains usable.
   * </ul>
   *
   * @param blank blank runtime override supplied by the parameterized fixture
   */
  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\t"})
  void blankRuntimeValuesDoNotHideTheLocalConfiguration(String blank) throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", blank);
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
   * Checks behavior with a valid environment key and a directory occupying the local configuration
   * path.
   *
   * <ul>
   *   <li>Input: a valid environment key and a directory occupying the local configuration path.
   *   <li>Action: resolve configuration.
   *   <li>Output: the environment override succeeds without reading the unusable file.
   * </ul>
   */
  @Test
  void environmentConfigurationWorksWithoutReadableLocalFile() throws Exception {
    Files.createDirectories(home.resolve(".trigger-warning/api.properties"));
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "environment-key"), settings()));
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
   * Checks behavior with no runtime key and no private properties file.
   *
   * <ul>
   *   <li>Input: no runtime key and no private properties file.
   *   <li>Action: resolve with and without a home and inspect the application classpath.
   *   <li>Output: no shared key is returned or packaged as an application resource.
   * </ul>
   */
  @Test
  void missingRuntimeCredentialsNeverUsePackagedCredentials() {
    assertNull(MovieApiFactory.resolveKey(Map.of(), new Properties()));
    assertNull(MovieApiFactory.resolveKey(Map.of(), settings()));
    assertNull(
        MovieApiFactory.class.getResource("/movie-api.properties"),
        "Private credential resources must not be copied onto the application classpath.");
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
  }

  /**
   * Checks behavior with environment, JVM, and local credentials made available one source at a
   * time.
   *
   * <ul>
   *   <li>Input: environment, JVM, and local credentials made available one source at a time.
   *   <li>Action: resolve after removing each higher-priority source.
   *   <li>Output: only explicit private sources supply the resulting credential.
   * </ul>
   */
  @Test
  void runtimeCredentialsResolveFromPrivateSourcesOnly() throws Exception {
    final Properties system = settings();
    assertEquals(
        "environment-key",
        MovieApiFactory.resolveKey(Map.of("DDD_API_KEY", "environment-key"), system));
    system.setProperty("ddd.api.key", "property-key");
    assertEquals("property-key", MovieApiFactory.resolveKey(Map.of(), system));
    system.remove("ddd.api.key");
    localFile("DDD_API_KEY=local-key\n");
    assertEquals("local-key", MovieApiFactory.resolveKey(Map.of(), system));
  }

  /**
   * Checks behavior with a private properties file with an empty credential.
   *
   * <ul>
   *   <li>Input: a private properties file with an empty credential.
   *   <li>Action: resolve without environment or JVM overrides.
   *   <li>Output: the API remains unconfigured instead of using a bundled fallback.
   * </ul>
   */
  @Test
  void emptyLocalConfigurationDoesNotEnableTheApi() throws Exception {
    localFile("DDD_API_KEY=   \n");
    assertNull(MovieApiFactory.resolveKey(Map.of(), settings()));
  }

  private Properties settings() {
    final Properties system = new Properties();
    system.setProperty("user.home", home.toString());
    return system;
  }

  private void localFile(String contents) throws IOException {
    Files.createDirectories(home.resolve(".trigger-warning"));
    Files.writeString(home.resolve(".trigger-warning/api.properties"), contents);
  }
}
