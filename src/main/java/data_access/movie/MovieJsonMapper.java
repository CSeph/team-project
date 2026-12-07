package data_access.movie;

import entity.movie.Movie;
import entity.movie.MovieWarning;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * MovieJsonMapper coordinates native provider objects returned by the HTTP adapter.
 *
 * <ul>
 *   <li>Input: native provider objects returned by the HTTP adapter.
 *   <li>Action: serves its immutable movie entities consumed by movie use cases responsibility
 *       through movie boundaries.
 *   <li>Output: results return to the calling movie component.
 * </ul>
 *
 * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
 */
public final class MovieJsonMapper {
  /**
   * Prevents construction of the JSON mapping utility.
   *
   * <ul>
   *   <li>Input: no caller input.
   *   <li>Action: prevents construction of the JSON mapping utility.
   *   <li>Output: the static provider mapping methods.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   */
  private MovieJsonMapper() {}

  /**
   * Maps details and reports while preserving provider fields.
   *
   * <ul>
   *   <li>Input: native item and ratings JSON from the HTTP adapter.
   *   <li>Action: maps details and reports while preserving provider fields.
   *   <li>Output: the selected-details movie entity.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param item item supplied by the caller for this operation
   * @param ratings ratings supplied by the caller for this operation
   * @param warningFailure warningFailure supplied by the caller for this operation
   * @return result supplied to the selected-details movie entity
   */
  public static Movie fromApi(JSONObject item, JSONArray ratings, String warningFailure) {
    return map(item, ratings, warningFailure, true);
  }

  /**
   * Maps metadata without implying reports were requested.
   *
   * <ul>
   *   <li>Input: one native search item from the HTTP adapter.
   *   <li>Action: maps metadata without implying reports were requested.
   *   <li>Output: the search use-case movie entity.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param item item supplied by the caller for this operation
   * @return result supplied to the search use-case movie entity
   */
  public static Movie fromSearchApi(JSONObject item) {
    return map(item, new JSONArray(), null, false);
  }

  /**
   * Builds one defensive movie snapshot.
   *
   * <ul>
   *   <li>Input: validated provider metadata and report availability.
   *   <li>Action: builds one defensive movie snapshot.
   *   <li>Output: the calling search or details mapper.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param item item supplied by the caller for this operation
   * @param ratings ratings supplied by the caller for this operation
   * @param warningFailure warningFailure supplied by the caller for this operation
   * @param reportsRequested reportsRequested supplied by the caller for this operation
   * @return result supplied to the calling search or details mapper
   */
  private static Movie map(
      JSONObject item, JSONArray ratings, String warningFailure, boolean reportsRequested) {
    final String id = positiveId(item.get("id"));
    final String title = item.getString("name");
    if (title.isBlank()) {
      throw new IllegalArgumentException("The movie title is missing.");
    }
    final List<String> genres = new ArrayList<>();
    if (item.has("genres") && !item.isNull("genres")) {
      final JSONArray rawGenres = item.getJSONArray("genres");
      for (int index = 0; index < rawGenres.length(); index++) {
        genres.add(rawGenres.getString(index));
      }
    }
    final Object year = item.opt("releaseYear");
    final Integer releaseYear = year == null || year == JSONObject.NULL ? null : integer(year);
    final List<MovieWarning> warnings = reportsRequested ? warnings(item, ratings) : List.of();
    final Map<String, Object> nativeData = new LinkedHashMap<>(item.toMap());
    if (reportsRequested) {
      nativeData.put("ratings", warningFailure == null ? ratings.toList() : null);
    }
    return new Movie(
        id,
        title,
        releaseYear != null && releaseYear > 0 ? releaseYear : Movie.UNKNOWN_YEAR,
        nullableText(item, "posterImage"),
        genres,
        Double.NaN,
        nullableText(item, "overview"),
        nativeData,
        warnings,
        warningFailure);
  }

  /**
   * Collects positive reports and validates their identities.
   *
   * <ul>
   *   <li>Input: native item topics and rating records.
   *   <li>Action: collects positive reports and validates their identities.
   *   <li>Output: the immutable movie warning list.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param item item supplied by the caller for this operation
   * @param ratings ratings supplied by the caller for this operation
   * @return result supplied to the immutable movie warning list
   */
  private static List<MovieWarning> warnings(JSONObject item, JSONArray ratings) {
    final String movieId = positiveId(item.get("id"));
    final Map<String, String> topicNames = new HashMap<>();
    final JSONArray stats = item.optJSONArray("topicItemStats");
    if (stats != null) {
      for (int index = 0; index < stats.length(); index++) {
        final JSONObject stat = stats.getJSONObject(index);
        topicNames.put(positiveId(stat.get("topicId")), optionalText(stat, "topicName"));
      }
    }
    final List<MovieWarning> warnings = new ArrayList<>();
    final Set<String> reportIds = new HashSet<>();
    final Set<String> topicsWithDetailedReports = new HashSet<>();
    for (int index = 0; index < ratings.length(); index++) {
      final JSONObject rating = ratings.getJSONObject(index);
      if (!movieId.equals(positiveId(rating.get("itemId")))) {
        throw new IllegalArgumentException("The report belongs to a different movie.");
      }
      final String reportId = positiveId(rating.get("id"));
      if (!reportIds.add(reportId)) {
        throw new IllegalArgumentException("The report identity is duplicated.");
      }
      final String topicId = positiveId(rating.get("topicId"));
      final int yes = integer(rating.get("yes"));
      if (yes < 0 || yes > 1) {
        throw new IllegalArgumentException("The report has an invalid yes vote.");
      }
      if (yes == 0) {
        continue;
      }
      topicsWithDetailedReports.add(topicId);
      final Long start = timestamp(rating, "position");
      Long end = timestamp(rating, "safePosition");
      if (start == null || end != null && end < start) {
        end = null;
      }
      final Object severityValue = rating.opt("severity");
      final Integer severity =
          severityValue == null || severityValue == JSONObject.NULL ? null : integer(severityValue);
      String description = optionalText(rating, "triggerDescription");
      if (description.isBlank()) {
        description = optionalText(rating, "cueDescription");
      }
      final String name = topicNames.getOrDefault(topicId, "Topic " + topicId);
      warnings.add(
          new MovieWarning(
              reportId,
              "ddd:" + topicId,
              name.isBlank() ? "Topic " + topicId : name,
              description,
              start,
              end,
              severity != null && severity > 0 ? severity : null));
    }
    if (stats != null) {
      for (int index = 0; index < stats.length(); index++) {
        final JSONObject stat = stats.getJSONObject(index);
        final String topicId = positiveId(stat.get("topicId"));
        final int positiveVotes = nonnegativeInteger(stat.opt("yesSum"));
        if (positiveVotes == 0 || topicsWithDetailedReports.contains(topicId)) {
          continue;
        }
        final String topicItemId =
            stat.has("topicItemId") && !stat.isNull("topicItemId")
                ? positiveId(stat.get("topicItemId"))
                : topicId;
        final String name = topicNames.getOrDefault(topicId, "Topic " + topicId);
        final String description =
            positiveVotes
                + " Does the Dog Die users reported this trigger. The provider returned no "
                + "individual scene details for this topic.";
        warnings.add(
            new MovieWarning(
                "summary-" + topicItemId,
                "ddd:" + topicId,
                name.isBlank() ? "Topic " + topicId : name,
                description,
                null,
                null,
                summarySeverity(stat)));
      }
    }
    warnings.sort(
        Comparator.comparing(
                MovieWarning::getStartMillis, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(MovieWarning::getId));
    return warnings;
  }

  private static Integer summarySeverity(JSONObject stat) {
    final JSONObject severity = stat.optJSONObject("severity");
    if (severity == null) {
      return null;
    }
    final Object verified = severity.opt("verified");
    if (verified instanceof Number && integer(verified) > 0) {
      return integer(verified);
    }
    final JSONArray counts = severity.optJSONArray("counts");
    if (counts == null || counts.isEmpty()) {
      return null;
    }
    int highestIndex = -1;
    int highestCount = 0;
    for (int index = 0; index < counts.length(); index++) {
      final int count = nonnegativeInteger(counts.opt(index));
      if (count > highestCount) {
        highestCount = count;
        highestIndex = index;
      }
    }
    return highestIndex < 0 ? null : highestIndex + 1;
  }

  private static int nonnegativeInteger(Object value) {
    if (!(value instanceof Number)) {
      return 0;
    }
    return Math.max(0, integer(value));
  }

  /**
   * Converts an available report timestamp to milliseconds.
   *
   * <ul>
   *   <li>Input: a provider rating and timestamp field prefix.
   *   <li>Action: converts an available report timestamp to milliseconds.
   *   <li>Output: optional timing in a MovieWarning.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param rating rating supplied by the caller for this operation
   * @param prefix prefix supplied by the caller for this operation
   * @return result supplied to optional timing in a MovieWarning
   */
  private static Long timestamp(JSONObject rating, String prefix) {
    final Integer[] parts = new Integer[3];
    for (int index = 0; index < 3; index++) {
      final Object value = rating.opt(prefix + (index + 1));
      if (!(value instanceof Number)) {
        return null;
      }
      parts[index] = integer(value);
    }
    if (parts[0] < 0
        || parts[0] > 10_000
        || parts[1] < 0
        || parts[1] > 59
        || parts[2] < 0
        || parts[2] > 59) {
      return null;
    }
    return (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L;
  }

  /**
   * Converts a provider number without truncation.
   *
   * <ul>
   *   <li>Input: a native numeric field.
   *   <li>Action: converts a provider number without truncation.
   *   <li>Output: metadata and report validation.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param value value supplied by the caller for this operation
   * @return result supplied to metadata and report validation
   */
  private static Integer integer(Object value) {
    if (!(value instanceof Number)) {
      throw new IllegalArgumentException("Expected a numeric API value.");
    }
    return new BigDecimal(value.toString()).intValueExact();
  }

  /**
   * Validates a stable positive provider identity.
   *
   * <ul>
   *   <li>Input: a native item or report identity.
   *   <li>Action: validates a stable positive provider identity.
   *   <li>Output: movie identity comparison and DTO construction.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param value value supplied by the caller for this operation
   * @return result supplied to movie identity comparison and DTO construction
   */
  private static String positiveId(Object value) {
    if (!(value instanceof Number)) {
      throw new IllegalArgumentException("Expected a numeric API identity.");
    }
    final long id = new BigDecimal(value.toString()).longValueExact();
    if (id <= 0) {
      throw new IllegalArgumentException("Expected a positive API identity.");
    }
    return Long.toString(id);
  }

  /**
   * Reads available provider text with an empty fallback.
   *
   * <ul>
   *   <li>Input: a native object and field name.
   *   <li>Action: reads available provider text with an empty fallback.
   *   <li>Output: human-readable movie or report text.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param value value supplied by the caller for this operation
   * @param key key supplied by the caller for this operation
   * @return result supplied to human-readable movie or report text
   */
  private static String optionalText(JSONObject value, String key) {
    final String text = nullableText(value, key);
    return text == null ? "" : text;
  }

  /**
   * Reads an optional native text field.
   *
   * <ul>
   *   <li>Input: a native object and field name.
   *   <li>Action: reads an optional native text field.
   *   <li>Output: movie metadata while retaining absent values.
   * </ul>
   *
   * <p>SOLID: SRP keeps provider field interpretation at the external boundary. Pattern: Adapter.
   *
   * @param value value supplied by the caller for this operation
   * @param key key supplied by the caller for this operation
   * @return result supplied to movie metadata while retaining absent values
   */
  private static String nullableText(JSONObject value, String key) {
    final Object field = value.opt(key);
    return field instanceof String && !((String) field).isBlank() ? (String) field : null;
  }
}
