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

/** Runtime credential resolution, including the no-environment IntelliJ launch regression. */
class MovieApiConfigurationTest {
  @TempDir Path home;

  @Test
  void environmentKeyOverridesSystemPropertyAndLocalFile() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", "property-key");
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "  environment-key  "), system));
  }

  @Test
  void systemPropertyWorksWhenEnvironmentIsUnset() throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", "  property-key  ");
    assertEquals("property-key", MovieApiFactory.configuredKey(Map.of(), system));
  }

  @Test
  void localConfigurationWorksWithoutAnyEnvironmentOrVmArguments() throws Exception {
    localFile("# Device-local settings\nDDD_API_KEY=  file-key  \n");
    assertEquals("file-key", MovieApiFactory.configuredKey(Map.of(), settings()));
  }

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

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\t"})
  void blankRuntimeValuesDoNotHideTheLocalConfiguration(String blank) throws Exception {
    localFile("DDD_API_KEY=file-key\n");
    final Properties system = settings();
    system.setProperty("ddd.api.key", blank);
    assertEquals("file-key", MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", blank), system));
  }

  @Test
  void missingConfigurationReturnsNoKeyWithoutCreatingAnyFile() {
    assertNull(MovieApiFactory.configuredKey(Map.of(), settings()));
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
  }

  @Test
  void literalEnvironmentVariableNameDoesNotConfigureTheApi() {
    assertNull(MovieApiFactory.configuredKey(Map.of("literal-key", "literal-key"), settings()));
  }

  @Test
  void unrelatedOrEmptyPropertiesDoNotBecomeCredentials() throws Exception {
    localFile("unrelated=value\nDDD_API_KEY=   \n");
    assertNull(MovieApiFactory.configuredKey(Map.of(), settings()));
  }

  @Test
  void environmentConfigurationWorksWithoutReadableLocalFile() throws Exception {
    Files.createDirectories(home.resolve(".trigger-warning/api.properties"));
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "environment-key"), settings()));
  }

  @Test
  void anUnreadableConfigurationHasAnActionableFailure() throws Exception {
    Files.createDirectories(home.resolve(".trigger-warning/api.properties"));
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertTrue(failure.getMessage().contains("DDD_API_KEY"));
    assertTrue(failure.getMessage().contains("api.properties"));
  }

  @Test
  void malformedPropertiesFailWithoutEchoingTheirContents() throws Exception {
    localFile("DDD_API_KEY=private-key-\\uZZZZ\n");
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class, () -> MovieApiFactory.configuredKey(Map.of(), settings()));
    assertFalse(failure.getMessage().contains("private-key"));
  }

  @Test
  void anUnavailableHomeDoesNotPreventEnvironmentConfiguration() {
    assertEquals(
        "environment-key",
        MovieApiFactory.configuredKey(Map.of("DDD_API_KEY", "environment-key"), new Properties()));
    assertNull(MovieApiFactory.configuredKey(Map.of(), new Properties()));
  }

  @Test
  void bundledConfigurationWorksWithoutRuntimeCredentialsOrUserHome() {
    final String key = MovieApiFactory.resolveKey(Map.of(), new Properties());
    assertTrue(key != null && !key.isBlank(), "The project resource must configure the API.");
    assertTrue(
        key.equals(MovieApiFactory.resolveKey(Map.of(), settings())),
        "The bundled setting must also work with a fresh user-home directory.");
    assertFalse(Files.exists(home.resolve(".trigger-warning")));
  }

  @Test
  void runtimeCredentialsTakePrecedenceOverTheBundledConfiguration() throws Exception {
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

  @Test
  void emptyLocalConfigurationFallsBackToTheBundledResource() throws Exception {
    final String bundled = MovieApiFactory.resolveKey(Map.of(), new Properties());
    localFile("DDD_API_KEY=   \n");
    assertTrue(
        bundled != null && bundled.equals(MovieApiFactory.resolveKey(Map.of(), settings())),
        "Blank local settings must retain the bundled project configuration.");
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
