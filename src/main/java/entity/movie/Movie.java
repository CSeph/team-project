package entity.movie;

import entity.media.Media;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates movie identity and stores immutable metadata and native provider values.
 *
 * <ul>
 *   <li>Input: API mappers, sample catalogues, and profile adapters supply movie fields.
 *   <li>Action: Validates movie identity and stores immutable metadata and native provider values.
 *   <li>Output: Search and details use cases receive the same framework-independent movie entity.
 * </ul>
 *
 * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
 *
 * <p>Pattern: Immutable value object used by the Adapter structure.
 */
public class Movie implements Media {
  public static final int UNKNOWN_YEAR = 0;
  private final String id;
  private final String title;
  private final int releaseYear;
  private final String posterUrl;
  private final List<String> genres;
  private final double voteAverage;
  private final String overview;
  private final Map<String, Object> apiData;
  private final List<MovieWarning> warnings;
  private final String warningFetchMessage;

  /**
   * Validates identity and takes immutable copies, preserving the existing seven-field constructor.
   *
   * <ul>
   *   <li>Input: A provider mapper, sample catalogue, or profile adapter supplies constructor
   *       fields.
   *   <li>Action: Validates identity and takes immutable copies, preserving the existing seven-
   *       field constructor.
   *   <li>Output: The caller receives a movie entity usable by both old teammates and the API use
   *       cases.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param id provider identity supplied by the selecting caller
   * @param title movie title supplied by the provider
   * @param releaseYear release year, with zero representing unknown metadata
   * @param posterUrl poster address, or null when absent
   * @param genres genre labels from the provider or selected search controls
   * @param voteAverage available movie score, or NaN when unknown
   * @param overview movie description supplied by the provider
   */
  public Movie(
      String id,
      String title,
      int releaseYear,
      String posterUrl,
      List<String> genres,
      double voteAverage,
      String overview) {
    this(
        id,
        title,
        releaseYear,
        posterUrl,
        genres,
        voteAverage,
        overview,
        nativeFields(id, title, releaseYear, posterUrl, genres, overview),
        List.of(),
        null);
  }

  /**
   * Validates identity and takes immutable copies, preserving the existing seven-field constructor.
   *
   * <ul>
   *   <li>Input: A provider mapper, sample catalogue, or profile adapter supplies constructor
   *       fields.
   *   <li>Action: Validates identity and takes immutable copies, preserving the existing seven-
   *       field constructor.
   *   <li>Output: The caller receives a movie entity usable by both old teammates and the API use
   *       cases.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param id provider identity supplied by the selecting caller
   * @param title movie title supplied by the provider
   * @param releaseYear release year, with zero representing unknown metadata
   * @param posterUrl poster address, or null when absent
   * @param genres genre labels from the provider or selected search controls
   * @param voteAverage available movie score, or NaN when unknown
   * @param overview movie description supplied by the provider
   * @param apiData native provider fields represented as plain Java values
   * @param warnings positive provider reports attached to this movie
   * @param warningFetchMessage report-retrieval failure, or null on success
   */
  public Movie(
      String id,
      String title,
      int releaseYear,
      String posterUrl,
      List<String> genres,
      double voteAverage,
      String overview,
      Map<String, Object> apiData,
      List<MovieWarning> warnings,
      String warningFetchMessage) {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("Movie id cannot be empty");
    }
    if (title == null || title.isBlank()) {
      throw new IllegalArgumentException("Movie title cannot be empty");
    }
    this.id = id;
    this.title = title;
    this.releaseYear = releaseYear;
    this.posterUrl = posterUrl;
    this.genres = genres == null ? List.of() : List.copyOf(genres);
    this.voteAverage = voteAverage;
    this.overview = overview;
    this.apiData = immutableMap(apiData);
    this.warnings = List.copyOf(warnings);
    this.warningFetchMessage = warningFetchMessage;
  }

  /**
   * Returns the provider movie identity without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the provider movie identity.
   *   <li>Action: Returns the provider movie identity without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the provider movie
   *       identity.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return provider movie identity
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the movie title without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie title.
   *   <li>Action: Returns the movie title without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the movie title.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return movie title
   */
  public String getTitle() {
    return title;
  }

  /**
   * Returns the release year, or zero when unknown without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the release year, or zero when unknown.
   *   <li>Action: Returns the release year, or zero when unknown without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the release year, or zero
   *       when unknown.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return release year, or zero when unknown
   */
  public int getReleaseYear() {
    return releaseYear;
  }

  /**
   * Returns the poster address, or null when absent without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the poster address, or null when absent.
   *   <li>Action: Returns the poster address, or null when absent without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the poster address, or null
   *       when absent.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return poster address, or null when absent
   */
  public String getPosterUrl() {
    return posterUrl;
  }

  /**
   * Returns the immutable genre labels without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable genre labels.
   *   <li>Action: Returns the immutable genre labels without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the immutable genre labels.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return immutable genre labels
   */
  public List<String> getGenres() {
    return genres;
  }

  /**
   * Returns the movie score, or NaN when unavailable without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie score, or NaN when unavailable.
   *   <li>Action: Returns the movie score, or NaN when unavailable without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the movie score, or NaN
   *       when unavailable.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return movie score, or NaN when unavailable
   */
  public double getVoteAverage() {
    return voteAverage;
  }

  /**
   * Returns the movie description without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie description.
   *   <li>Action: Returns the movie description without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the movie description.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return movie description
   */
  public String getOverview() {
    return overview;
  }

  /**
   * Returns the deeply immutable native provider fields without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the deeply immutable native provider fields.
   *   <li>Action: Returns the deeply immutable native provider fields without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the deeply immutable native
   *       provider fields.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return deeply immutable native provider fields
   */
  public Map<String, Object> getApiData() {
    return apiData;
  }

  /**
   * Returns the immutable positive community reports without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable positive community reports.
   *   <li>Action: Returns the immutable positive community reports without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the immutable positive
   *       community reports.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return immutable positive community reports
   */
  public List<MovieWarning> getWarnings() {
    return warnings;
  }

  /**
   * Returns the report-retrieval failure, or null when none without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the report-retrieval failure, or null when none.
   *   <li>Action: Returns the report-retrieval failure, or null when none without performing I/O.
   *   <li>Output: Search/details use cases and outer presenters receive the report-retrieval
   *       failure, or null when none.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return report-retrieval failure, or null when none
   */
  public String getWarningFetchMessage() {
    return warningFetchMessage;
  }

  /**
   * Distinguishes retrieved reports from unavailable or unrequested reports.
   *
   * <ul>
   *   <li>Input: The movie constructor stored the provider fields and any report-retrieval failure.
   *   <li>Action: Distinguishes retrieved reports from unavailable or unrequested reports.
   *   <li>Output: The metadata panel receives available, unavailable, or not_requested status text.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return the value described in the output bullet
   */
  public String getWarningFetchStatus() {
    return warningFetchMessage != null
        ? "unavailable"
        : apiData.containsKey("ratings") ? "available" : "not_requested";
  }

  /**
   * Builds equivalent plain-Java provider keys for that legacy constructor.
   *
   * <ul>
   *   <li>Input: The legacy movie constructor supplies its existing metadata fields.
   *   <li>Action: Builds equivalent plain-Java provider keys for that legacy constructor.
   *   <li>Output: The canonical constructor receives a map that can later be presented as native
   *       JSON.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param id provider identity supplied by the selecting caller
   * @param title movie title supplied by the provider
   * @param year positive release year selected by the search controls
   * @param poster value supplied by the calling component
   * @param genres genre labels from the provider or selected search controls
   * @param overview movie description supplied by the provider
   * @return plain-Java provider fields
   */
  private static Map<String, Object> nativeFields(
      String id, String title, int year, String poster, List<String> genres, String overview) {
    final Map<String, Object> values = new LinkedHashMap<>();
    values.put("id", id);
    values.put("name", title);
    values.put("releaseYear", year > 0 ? year : null);
    values.put("posterImage", poster);
    values.put("genres", genres == null ? List.of() : genres);
    values.put("overview", overview);
    return values;
  }

  /**
   * Copies entries and recursively freezes their nested values.
   *
   * <ul>
   *   <li>Input: The canonical constructor or recursive copier supplies a provider-field map.
   *   <li>Action: Copies entries and recursively freezes their nested values.
   *   <li>Output: The movie snapshot receives an unmodifiable map safe for presenters to share.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param input plain-Java value or request supplied by the calling operation
   * @return deeply immutable provider-field map
   */
  private static Map<String, Object> immutableMap(Map<String, Object> input) {
    final Map<String, Object> copy = new LinkedHashMap<>();
    input.forEach((key, value) -> copy.put(key, immutable(value)));
    return Collections.unmodifiableMap(copy);
  }

  /**
   * Copies supported plain-Java values and rejects unsupported object types.
   *
   * <ul>
   *   <li>Input: The provider-field copier supplies one scalar, nested map, or nested list.
   *   <li>Action: Copies supported plain-Java values and rejects unsupported object types.
   *   <li>Output: The parent map/list receives an immutable value without a JSON-library
   *       dependency.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie data and its invariants separate from HTTP and Swing.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param value value supplied by the calling presenter or copier
   * @return immutable scalar, map, or list
   */
  private static Object immutable(Object value) {
    if (value instanceof Map<?, ?>) {
      final Map<String, Object> copy = new LinkedHashMap<>();
      ((Map<?, ?>) value)
          .forEach(
              (key, item) -> {
                if (!(key instanceof String)) {
                  throw new IllegalArgumentException("Provider object keys must be strings.");
                }
                copy.put((String) key, immutable(item));
              });
      return Collections.unmodifiableMap(copy);
    }
    if (value instanceof List<?>) {
      final List<Object> copy = new ArrayList<>();
      for (Object item : (List<?>) value) {
        copy.add(immutable(item));
      }
      return Collections.unmodifiableList(copy);
    }
    if (value == null
        || value instanceof String
        || value instanceof Number
        || value instanceof Boolean) {
      return value;
    }
    throw new IllegalArgumentException("Provider fields must contain JSON-compatible values.");
  }
}
