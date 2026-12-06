package data_access.supabase;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;

/**
 * Supplies account adapters with the same public project settings bundled for movie retrieval.
 *
 * <ul>
 *   <li>Input: deployment environment overrides and movie-supabase.properties on the classpath.
 *   <li>Action: resolves the project URL and public client key without making network requests.
 *   <li>Output: existing account adapters can start in IntelliJ or a packaged application.
 * </ul>
 *
 * <p>SOLID: SRP confines configuration loading to this class. Pattern: configuration Adapter.
 */
public final class SupabaseConfig {
  private static final Properties SETTINGS =
      resolve(System.getenv(), SupabaseConfig.class.getClassLoader());

  public static final String SUPABASE_URL = SETTINGS.getProperty("SUPABASE_URL");
  public static final String SUPABASE_KEY = SETTINGS.getProperty("SUPABASE_KEY");

  private SupabaseConfig() {}

  /**
   * Reports whether existing account composition has both required public settings.
   *
   * <ul>
   *   <li>Input: AppBuilder asks whether account adapters can be constructed.
   *   <li>Action: checks the resolved URL/key for absent values.
   *   <li>Output: composition receives its existing configured/unconfigured result.
   * </ul>
   *
   * @return whether both public connection settings are present
   */
  public static boolean isConfigured() {
    return SUPABASE_URL != null && SUPABASE_KEY != null;
  }

  /**
   * Resolves settings with explicit sources for isolated configuration tests.
   *
   * <ul>
   *   <li>Input: the process environment and a class loader supplying public settings.
   *   <li>Action: preserves environment overrides and otherwise reads the bundled resource.
   *   <li>Output: normalized URL/key values return without logging either setting.
   * </ul>
   *
   * <p>SOLID: DIP injects resource access for tests. Pattern: Adapter. Resource IO failures become
   * a controlled startup error; complete environment settings do not depend on resource access.
   *
   * @param environment process or test environment variables
   * @param resources class loader containing the public configuration
   * @return resolved settings, with absent values omitted
   */
  static Properties resolve(Map<String, String> environment, ClassLoader resources) {
    final String url = nonblank(environment.get("SUPABASE_URL"));
    final String key =
        first(environment.get("SUPABASE_KEY"), environment.get("SUPABASE_PUBLISHABLE_KEY"));
    final Properties bundled = new Properties();
    if (url == null || key == null) {
      try (InputStream input = resources.getResourceAsStream("movie-supabase.properties")) {
        if (input != null) {
          bundled.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
      } catch (IOException | IllegalArgumentException exception) {
        throw new IllegalStateException("Cannot read the public Supabase settings.", exception);
      }
    }
    final Properties resolved = new Properties();
    final String selectedUrl = first(url, bundled.getProperty("SUPABASE_URL"));
    final String selectedKey =
        first(
            key,
            first(
                bundled.getProperty("SUPABASE_KEY"),
                bundled.getProperty("SUPABASE_PUBLISHABLE_KEY")));
    if (selectedUrl != null) {
      resolved.setProperty("SUPABASE_URL", selectedUrl);
    }
    if (selectedKey != null) {
      resolved.setProperty("SUPABASE_KEY", selectedKey);
    }
    return resolved;
  }

  /** Selects the first nonblank public setting without retaining whitespace. */
  private static String first(String primary, String fallback) {
    final String value = nonblank(primary);
    return value == null ? nonblank(fallback) : value;
  }

  /** Normalizes a public setting, returning null when it was omitted. */
  private static String nonblank(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}
