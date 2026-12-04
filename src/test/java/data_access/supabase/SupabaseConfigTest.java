package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Checks account configuration without consulting actual credentials or the process environment.
 *
 * <ul>
 *   <li>Input: synthetic environment maps and isolated public-settings resources.
 *   <li>Action: resolves settings through the production configuration helper.
 *   <li>Output: assertions identify precedence, normalization, and safe resource failures.
 * </ul>
 *
 * <p>SOLID: DIP substitutes configuration sources. Pattern: configuration-fixture strategy.
 */
class SupabaseConfigTest {
  private static final String BUNDLED =
      "SUPABASE_URL=https://bundled.example\n"
          + "SUPABASE_PUBLISHABLE_KEY=sb_publishable_bundled-fixture\n";

  /**
   * Covers a recipient who runs the application without creating local environment settings.
   *
   * <ul>
   *   <li>Input: an empty environment and bundled public project settings.
   *   <li>Action: resolves the account URL and public client key.
   *   <li>Output: account configuration uses the same bundled project as movie retrieval.
   * </ul>
   */
  @Test
  void bundledPublicSettingsSupplyAccountsWithoutEnvironmentVariables() {
    final Properties settings = SupabaseConfig.resolve(Map.of(), resource(BUNDLED));
    assertEquals("https://bundled.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_bundled-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers an existing run configuration using the original SUPABASE_KEY variable.
   *
   * <ul>
   *   <li>Input: both environment key aliases and conflicting bundled defaults.
   *   <li>Action: resolves a complete deployment override.
   *   <li>Output: the legacy environment key has priority over the publishable alias and bundle.
   * </ul>
   */
  @Test
  void originalEnvironmentKeyTakesPriorityOverThePublishableAliasAndBundle() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(
                "SUPABASE_URL", "https://override.example",
                "SUPABASE_KEY", "sb_publishable_original-fixture",
                "SUPABASE_PUBLISHABLE_KEY", "sb_publishable_alias-fixture"),
            resource(BUNDLED));
    assertEquals("https://override.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_original-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers a deployment using the publishable-key name already supported by the movie backend.
   *
   * <ul>
   *   <li>Input: an environment URL and publishable key without the legacy key variable.
   *   <li>Action: resolves the two account configuration fields.
   *   <li>Output: the publishable alias overrides bundled configuration.
   * </ul>
   */
  @Test
  void publishableEnvironmentAliasSuppliesTheAccountClientKey() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(
                "SUPABASE_URL", "https://override.example",
                "SUPABASE_PUBLISHABLE_KEY", "sb_publishable_alias-fixture"),
            resource(BUNDLED));
    assertEquals("https://override.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_alias-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers a partial environment override that retains the other bundled setting.
   *
   * <ul>
   *   <li>Input: an environment URL and bundled public client key.
   *   <li>Action: resolves each field independently.
   *   <li>Output: the explicit URL wins while the bundled key remains available.
   * </ul>
   */
  @Test
  void partialEnvironmentUsesBundledFallbackForTheMissingField() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of("SUPABASE_URL", "https://override.example"), resource(BUNDLED));
    assertEquals("https://override.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_bundled-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers older bundled configuration that declares both public-key aliases.
   *
   * <ul>
   *   <li>Input: conflicting bundled key fields and no deployment override.
   *   <li>Action: resolves the account key using the documented alias order.
   *   <li>Output: the bundled legacy key wins over the bundled publishable key.
   * </ul>
   */
  @Test
  void bundledOriginalKeyPrecedesTheBundledPublishableAlias() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(), resource(BUNDLED + "SUPABASE_KEY=sb_publishable_legacy-fixture\n"));
    assertEquals("sb_publishable_legacy-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers copied run settings with whitespace and blank legacy aliases.
   *
   * <ul>
   *   <li>Input: padded environment values and an empty original key variable.
   *   <li>Action: normalizes values before applying alias precedence.
   *   <li>Output: surrounding whitespace disappears and a blank alias does not mask a real key.
   * </ul>
   */
  @Test
  void valuesAreTrimmedAndBlankEnvironmentAliasesDoNotMaskFallbacks() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(
                "SUPABASE_URL", "  https://override.example  ",
                "SUPABASE_KEY", " \t ",
                "SUPABASE_PUBLISHABLE_KEY", "  sb_publishable_alias-fixture  "),
            resource(BUNDLED));
    assertEquals("https://override.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_alias-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers a run configuration whose account variables were created but left blank.
   *
   * <ul>
   *   <li>Input: whitespace-only environment fields and padded bundled defaults.
   *   <li>Action: ignores blank overrides and trims bundled values.
   *   <li>Output: the bundled public project remains usable.
   * </ul>
   */
  @Test
  void blankEnvironmentValuesFallBackToTrimmedBundledSettings() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of("SUPABASE_URL", "  ", "SUPABASE_KEY", "\t"),
            resource(
                "SUPABASE_URL=  https://bundled.example  \n"
                    + "SUPABASE_KEY=   \n"
                    + "SUPABASE_PUBLISHABLE_KEY=  sb_publishable_bundled-fixture  \n"));
    assertEquals("https://bundled.example", settings.getProperty("SUPABASE_URL"));
    assertEquals("sb_publishable_bundled-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  /**
   * Covers a development build with neither deployment variables nor the optional resource.
   *
   * <ul>
   *   <li>Input: no environment settings and a class loader without bundled configuration.
   *   <li>Action: resolves the optional configuration source.
   *   <li>Output: both fields remain absent rather than inventing a project or credential.
   * </ul>
   */
  @Test
  void missingResourceWithoutOverridesLeavesSettingsUnconfigured() {
    final Properties settings = SupabaseConfig.resolve(Map.of(), new ClassLoader(null) {});
    assertEquals("", settings.getProperty("SUPABASE_URL", ""));
    assertEquals("", settings.getProperty("SUPABASE_KEY", ""));
  }

  /**
   * Covers an unavailable bundled resource when an environment override is incomplete.
   *
   * <ul>
   *   <li>Input: a configured URL but no key and a stream that throws IOException.
   *   <li>Action: attempts to read the required bundled fallback.
   *   <li>Output: resolution reports a controlled configuration failure without exposing values.
   * </ul>
   */
  @Test
  void unreadableFallbackProducesControlledFailure() {
    final IllegalStateException failure =
        assertThrows(
            IllegalStateException.class,
            () ->
                SupabaseConfig.resolve(
                    Map.of("SUPABASE_URL", "https://override.example"), unreadableResource()));
    assertFalse(failure.getMessage().contains("https://override.example"));
  }

  /**
   * Covers a malformed properties file rather than silently accepting partial configuration.
   *
   * <ul>
   *   <li>Input: a bundled field with an invalid properties Unicode escape.
   *   <li>Action: loads configuration without complete environment overrides.
   *   <li>Output: resolution raises a safe IllegalStateException.
   * </ul>
   */
  @Test
  void malformedPropertiesProduceControlledFailure() {
    assertThrows(
        IllegalStateException.class,
        () -> SupabaseConfig.resolve(Map.of(), resource("SUPABASE_KEY=\\uZZZZ\n")));
  }

  /**
   * Covers an externally configured deployment whose optional bundled file cannot be read.
   *
   * <ul>
   *   <li>Input: both required environment values and a failing resource loader.
   *   <li>Action: resolves the complete override before attempting resource access.
   *   <li>Output: startup succeeds without opening the unnecessary bundled file.
   * </ul>
   */
  @Test
  void completeEnvironmentDoesNotOpenAnUnreadableResource() {
    final AtomicInteger opens = new AtomicInteger();
    final ClassLoader resources =
        new ClassLoader(null) {
          @Override
          public InputStream getResourceAsStream(String name) {
            opens.incrementAndGet();
            throw new AssertionError("Complete environment settings should bypass resources.");
          }
        };
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(
                "SUPABASE_URL", "https://override.example",
                "SUPABASE_KEY", "sb_publishable_override-fixture"),
            resources);
    assertEquals("https://override.example", settings.getProperty("SUPABASE_URL"));
    assertEquals(0, opens.get());
  }

  /**
   * Covers a complete deployment using the newer key alias while the bundled file is malformed.
   *
   * <ul>
   *   <li>Input: a complete URL/publishable-key override and malformed optional properties.
   *   <li>Action: resolves environment settings without parsing the unnecessary resource.
   *   <li>Output: the external settings remain usable.
   * </ul>
   */
  @Test
  void completePublishableEnvironmentIgnoresMalformedResource() {
    final Properties settings =
        SupabaseConfig.resolve(
            Map.of(
                "SUPABASE_URL", "https://override.example",
                "SUPABASE_PUBLISHABLE_KEY", "sb_publishable_alias-fixture"),
            resource("SUPABASE_KEY=\\uZZZZ\n"));
    assertEquals("sb_publishable_alias-fixture", settings.getProperty("SUPABASE_KEY"));
  }

  private static ClassLoader resource(String contents) {
    return new ClassLoader(null) {
      @Override
      public InputStream getResourceAsStream(String name) {
        return "movie-supabase.properties".equals(name)
            ? new ByteArrayInputStream(contents.getBytes(StandardCharsets.UTF_8))
            : null;
      }
    };
  }

  private static ClassLoader unreadableResource() {
    return new ClassLoader(null) {
      @Override
      public InputStream getResourceAsStream(String name) {
        return new InputStream() {
          @Override
          public int read() throws IOException {
            throw new IOException("Synthetic resource failure.");
          }
        };
      }
    };
  }
}
