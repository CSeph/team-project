package entity.movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Movie metadata with an immutable, JSON-library-independent snapshot of native provider fields.
 */
public class Movie {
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

  /** Preserves the existing constructor used by sample data, filters, and teammates' code. */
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

  /** Accepts provider fields as plain Java values; nested maps and lists are copied defensively. */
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

  public String getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public int getReleaseYear() {
    return releaseYear;
  }

  public String getPosterUrl() {
    return posterUrl;
  }

  public List<String> getGenres() {
    return genres;
  }

  public double getVoteAverage() {
    return voteAverage;
  }

  public String getOverview() {
    return overview;
  }

  public Map<String, Object> getApiData() {
    return apiData;
  }

  public List<MovieWarning> getWarnings() {
    return warnings;
  }

  public String getWarningFetchMessage() {
    return warningFetchMessage;
  }

  /** Distinguishes unknown reports from a successfully fetched empty list. */
  public String getWarningFetchStatus() {
    return warningFetchMessage != null
        ? "unavailable"
        : apiData.containsKey("ratings") ? "available" : "not_requested";
  }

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

  private static Map<String, Object> immutableMap(Map<String, Object> input) {
    final Map<String, Object> copy = new LinkedHashMap<>();
    input.forEach((key, value) -> copy.put(key, immutable(value)));
    return Collections.unmodifiableMap(copy);
  }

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
