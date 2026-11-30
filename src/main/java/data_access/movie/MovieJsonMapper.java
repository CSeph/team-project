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
 * Maps native provider JSON at the external boundary, leaving the core JSON-library independent.
 */
public final class MovieJsonMapper {
  private MovieJsonMapper() {}

  /** Maps details and reports, preserving all native provider fields and unknown values. */
  public static Movie fromApi(JSONObject item, JSONArray ratings, String warningFailure) {
    return map(item, ratings, warningFailure, true);
  }

  /** Maps a search result without implying that community reports have been requested. */
  public static Movie fromSearchApi(JSONObject item) {
    return map(item, new JSONArray(), null, false);
  }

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
    final List<MovieWarning> warnings =
        warningFailure == null ? warnings(item, ratings) : List.of();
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

  private static List<MovieWarning> warnings(JSONObject item, JSONArray ratings) {
    if (ratings.isEmpty()) {
      return List.of();
    }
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
    warnings.sort(
        Comparator.comparing(
                MovieWarning::getStartMillis, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(MovieWarning::getId));
    return warnings;
  }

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

  private static Integer integer(Object value) {
    if (!(value instanceof Number)) {
      throw new IllegalArgumentException("Expected a numeric API value.");
    }
    return new BigDecimal(value.toString()).intValueExact();
  }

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

  private static String optionalText(JSONObject value, String key) {
    final String text = nullableText(value, key);
    return text == null ? "" : text;
  }

  private static String nullableText(JSONObject value, String key) {
    final Object field = value.opt(key);
    return field instanceof String && !((String) field).isBlank() ? (String) field : null;
  }
}
