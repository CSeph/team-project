package data_access.timeline;

import data_access.movie.SupabaseMovieDataAccessObject;
import data_access.supabase.SupabaseHttpClient;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.location.UnspecifiedLocation;
import entity.media.MediaTimelineState;
import entity.movie.Movie;
import entity.movie.MovieWarning;
import entity.review.WarningReview;
import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.LocationBound;
import entity.warning.TriggerWarningEntry;
import java.io.IOException;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsDataAccessInterface;
import use_case.timeline.TimelineDataAccess;
import use_case.timeline.TriggerCategoryMapper;
import use_case.review_warning.ReviewWarningDataAccessInterface;

/**
 * Supabase persistence implementation for stored consolidated timelines, raw community trigger
 * entries, and attached warning reviews, optionally combined with DoesTheDogDie report mapping.
 */
public class SupabaseTimelineDataAccess
    implements TimelineDataAccess, ReviewWarningDataAccessInterface {
  private static final String TIMELINES = "media_timelines";
  private static final String WARNINGS = "consolidated_warnings";
  private static final String COMMUNITY_WARNINGS = "community_trigger_warnings";
  private static final String COMMUNITY_REVIEWS = "community_warning_reviews";

  private final SupabaseHttpClient http;
  private final TriggerCategoryMapper categoryMapper;
  private final MovieDetailsDataAccessInterface movieDataAccess;
  private final Supplier<String> accessToken;
  private final Supplier<String> userId;

  /**
   * Creates a Supabase timeline data access object.
   *
   * @param supabaseUrl Supabase REST project base URL
   * @param supabaseKey Supabase API key
   * @param categoryMapper mapper translating external provider topics into {@code TriggerCategory}
   */
  public SupabaseTimelineDataAccess(
      String supabaseUrl, String supabaseKey, TriggerCategoryMapper categoryMapper) {
    this(supabaseUrl, supabaseKey, categoryMapper, () -> null, () -> null);
  }

  /**
   * Creates a timeline adapter using the supplied account token for protected cache writes.
   *
   * @param supabaseUrl Supabase REST project base URL
   * @param supabaseKey Supabase API key
   * @param categoryMapper mapper translating provider topics into trigger categories
   * @param accessToken supplier for the active account's access token
   */
  public SupabaseTimelineDataAccess(
      String supabaseUrl,
      String supabaseKey,
      TriggerCategoryMapper categoryMapper,
      Supplier<String> accessToken) {
    this(supabaseUrl, supabaseKey, categoryMapper, accessToken, () -> null);
  }

  /** Creates a user-scoped timeline cache adapter. */
  public SupabaseTimelineDataAccess(
      String supabaseUrl,
      String supabaseKey,
      TriggerCategoryMapper categoryMapper,
      Supplier<String> accessToken,
      Supplier<String> userId) {
    this(
        new SupabaseHttpClient(supabaseUrl, supabaseKey),
        categoryMapper,
        new SupabaseMovieDataAccessObject(new SupabaseHttpClient(supabaseUrl, supabaseKey)),
        accessToken,
        userId);
  }

  /**
   * Creates a timeline adapter with injected provider sources for tests and application wiring.
   *
   * @param http bounded Supabase REST transport
   * @param categoryMapper maps provider topics to known categories
   * @param movieDataAccess retrieves provider reports attached to a movie
   * @param accessToken supplies the current user's token, or null when signed out
   */
  public SupabaseTimelineDataAccess(
      SupabaseHttpClient http,
      TriggerCategoryMapper categoryMapper,
      MovieDetailsDataAccessInterface movieDataAccess,
      Supplier<String> accessToken) {
    this(http, categoryMapper, movieDataAccess, accessToken, () -> null);
  }

  /** Creates a timeline adapter with user-scoped cache identity. */
  public SupabaseTimelineDataAccess(
      SupabaseHttpClient http,
      TriggerCategoryMapper categoryMapper,
      MovieDetailsDataAccessInterface movieDataAccess,
      Supplier<String> accessToken,
      Supplier<String> userId) {
    this.http = Objects.requireNonNull(http, "http must not be null");
    this.categoryMapper =
        Objects.requireNonNull(categoryMapper, "categoryMapper must not be null");
    this.movieDataAccess =
        Objects.requireNonNull(movieDataAccess, "movieDataAccess must not be null");
    this.accessToken = Objects.requireNonNull(accessToken, "accessToken must not be null");
    this.userId = Objects.requireNonNull(userId, "userId must not be null");
  }

  @Override
  public MediaTimelineState getTimeline(String mediaId) {
    final String ownerId = userId.get();
    if (ownerId == null || ownerId.isBlank()) {
      return null;
    }
    final JSONArray states =
        getRows(
            TIMELINES
                + "?select=out_of_date&media_id=eq."
                + encode(requireMediaId(mediaId))
                + "&owner_id=eq."
                + encode(ownerId));
    if (states.isEmpty()) {
      return null;
    }
    final boolean outOfDate = states.getJSONObject(0).optBoolean("out_of_date", true);
    final ReadTimelineWarnings cached = readConsolidatedWarnings(mediaId, ownerId);
    return new MediaTimelineState(
        mediaId, cached.warnings, outOfDate || cached.missingLocationVariant);
  }

  @Override
  public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {
    requireMediaId(mediaId);
    final String ownerId = userId.get();
    if (ownerId == null || ownerId.isBlank()) {
      return;
    }
    final List<ConsolidatedTriggerWarning> safeWarnings =
        warnings == null ? List.of() : List.copyOf(warnings);

    // Leave the cache stale until both the replacement rows and fresh state are persisted.
    writeTimelineState(mediaId, ownerId, true);
    request(
        "DELETE",
        WARNINGS
            + "?media_id=eq."
            + encode(mediaId)
            + "&owner_id=eq."
            + encode(ownerId),
        null,
        "return=minimal");
    if (!safeWarnings.isEmpty()) {
      final JSONArray rows = new JSONArray();
      for (ConsolidatedTriggerWarning warning : safeWarnings) {
        rows.put(toRow(mediaId, ownerId, warning));
      }
      request(
          "POST",
          WARNINGS,
          rows.toString(),
          "return=minimal");
    }
    writeTimelineState(mediaId, ownerId, false);
  }

  @Override
  public void markTimelineOutOfDate(String mediaId) {
    final String ownerId = userId.get();
    if (ownerId != null && !ownerId.isBlank()) {
      writeTimelineState(requireMediaId(mediaId), ownerId, true);
    }
  }

  @Override
  public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
    final String id = requireMediaId(mediaId);
    final JSONArray rows =
        getRows(
            COMMUNITY_WARNINGS
                + "?select=id,media_id,author_id,description,severity,start_seconds,end_seconds,"
                + "community_trigger_categories(name,display_name,description)&media_id=eq."
                + encode(id)
                + "&order=created_at,id");
    final List<TriggerWarningEntry> result = new ArrayList<>();
    final Map<String, List<WarningReview>> reviews = readReviews(rows);
    for (int index = 0; index < rows.length(); index++) {
      final JSONObject row = rows.getJSONObject(index);
      result.add(fromCommunityRow(row, reviews.getOrDefault(row.getString("id"), List.of())));
    }

    try {
      final Movie movie = movieDataAccess.getMovie(id);
      if (movie != null) {
        for (MovieWarning warning : movie.getWarnings()) {
          result.add(fromMovieWarning(movie, warning));
        }
      }
    } catch (MovieDataAccessException ignored) {
      // Provider reports are optional; community reports remain usable when the provider is down.
    }
    return List.copyOf(result);
  }

  @Override
  public void saveReview(WarningReview review) {
    Objects.requireNonNull(review, "review must not be null");
    final String currentUserId = userId.get();
    if (currentUserId == null || !currentUserId.equals(review.getReviewerId())) {
      throw new IllegalStateException("Sign in again before submitting this review.");
    }
    final JSONObject row =
        new JSONObject()
            .put("warning_id", review.getWarningEntryId())
            .put("reviewer_id", review.getReviewerId())
            .put("start_timing", nullable(review.getStartTiming()))
            .put("end_timing", nullable(review.getEndTiming()))
            .put("description_accuracy", nullable(review.getDescriptionAccuracy()))
            .put("severity_accuracy", nullable(review.getSeverityAccuracy()));
    request(
        "POST",
        COMMUNITY_REVIEWS + "?on_conflict=warning_id,reviewer_id",
        row.toString(),
        "resolution=merge-duplicates,return=minimal");
  }

  @Override
  public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
    if (warningId == null || warningId.isBlank()) {
      return null;
    }
    final String ownerId = userId.get();
    if (ownerId == null || ownerId.isBlank()) {
      return null;
    }
    final JSONArray rows =
        getRows(
            WARNINGS
                + "?select=*&id=eq."
                + encode(warningId)
                + "&owner_id=eq."
                + encode(ownerId));
    return rows.isEmpty() ? null : fromRow(rows.getJSONObject(0));
  }

  @Override
  public List<TriggerWarningEntry> getEntriesByIds(String mediaId, List<String> warningIds) {
    if (warningIds == null || warningIds.isEmpty()) {
      return List.of();
    }
    final Map<String, TriggerWarningEntry> entriesById = new LinkedHashMap<>();
    for (TriggerWarningEntry entry : getRawWarnings(requireMediaId(mediaId))) {
      entriesById.put(entry.getId(), entry);
    }
    final List<TriggerWarningEntry> result = new ArrayList<>();
    for (String warningId : warningIds) {
      final TriggerWarningEntry entry = entriesById.get(warningId);
      if (entry != null) {
        result.add(entry);
      }
    }
    return List.copyOf(result);
  }

  private ReadTimelineWarnings readConsolidatedWarnings(
      String mediaId, String ownerId) {
    final JSONArray rows =
        getRows(
            WARNINGS
                + "?select=*&media_id=eq."
                + encode(mediaId)
                + "&owner_id=eq."
                + encode(ownerId)
                + "&order=start_millis.asc.nullslast,id.asc");
    final List<ConsolidatedTriggerWarning> warnings = new ArrayList<>();
    boolean missingLocationVariant = false;
    for (int index = 0; index < rows.length(); index++) {
      final JSONObject row = rows.getJSONObject(index);
      final JSONObject variants = row.optJSONObject("location_variants");
      if (variants == null
          || variants.optJSONObject("tightest") == null
          || variants.optJSONObject("widest") == null
          || variants.optJSONObject("average") == null) {
        missingLocationVariant = true;
      } else {
        warnings.add(fromRow(row));
      }
    }
    return new ReadTimelineWarnings(List.copyOf(warnings), missingLocationVariant);
  }

  private static final class ReadTimelineWarnings {
    private final List<ConsolidatedTriggerWarning> warnings;
    private final boolean missingLocationVariant;

    private ReadTimelineWarnings(
        List<ConsolidatedTriggerWarning> warnings, boolean missingLocationVariant) {
      this.warnings = warnings;
      this.missingLocationVariant = missingLocationVariant;
    }
  }

  private void writeTimelineState(String mediaId, String ownerId, boolean outOfDate) {
    final JSONObject state =
        new JSONObject()
            .put("media_id", mediaId)
            .put("owner_id", ownerId)
            .put("out_of_date", outOfDate);
    final JSONArray rows = new JSONArray().put(state);
    request(
        "POST",
        TIMELINES + "?on_conflict=media_id,owner_id",
        rows.toString(),
        "resolution=merge-duplicates,return=minimal");
  }

  private JSONObject toRow(
      String mediaId, String ownerId, ConsolidatedTriggerWarning warning) {
    final JSONObject row =
        new JSONObject()
            .put("id", warning.getId())
            .put("media_id", mediaId)
            .put("owner_id", ownerId)
            .put("category_name", warning.getCategory().getName())
            .put("category_display_name", warning.getCategory().getDisplayName())
            .put("severity", warning.getSeverity().name())
            .put("description", warning.getDescription())
            .put("confidence_score", warning.getConfidenceScore())
            .put("contributing_warning_ids", new JSONArray(warning.getContributingWarningIds()))
            .put(
                "location_variants",
                new JSONObject()
                    .put("tightest", toLocationRow(warning.getLocation(LocationBound.TIGHTEST)))
                    .put("widest", toLocationRow(warning.getLocation(LocationBound.WIDEST)))
                    .put("average", toLocationRow(warning.getLocation(LocationBound.AVERAGE))));
    return row;
  }

  private static JSONObject toLocationRow(TriggerLocation location) {
    if (location instanceof TimeSpanLocation) {
      final TimeSpanLocation span = (TimeSpanLocation) location;
      return new JSONObject()
          .put("type", "time_span")
          .put("start_millis", span.getStartMillis())
          .put("end_millis", span.getEndMillis());
    }
    return new JSONObject()
        .put("type", "unspecified")
        .put("label", location.formatLocation());
  }

  private ConsolidatedTriggerWarning fromRow(JSONObject row) {
    final JSONObject variants = row.getJSONObject("location_variants");
    final TriggerLocation tightest = fromLocationRow(variants.getJSONObject("tightest"));
    final TriggerLocation widest = fromLocationRow(variants.getJSONObject("widest"));
    final TriggerLocation average = fromLocationRow(variants.getJSONObject("average"));
    final JSONArray ids = row.optJSONArray("contributing_warning_ids");
    final List<String> contributingIds = new ArrayList<>();
    if (ids != null) {
      for (int index = 0; index < ids.length(); index++) {
        contributingIds.add(ids.getString(index));
      }
    }
    return new ConsolidatedTriggerWarning(
        row.getString("id"),
        row.getString("media_id"),
        new TriggerCategory(row.getString("category_name"), row.getString("category_display_name")),
        SeverityThreshold.valueOf(row.getString("severity")),
        tightest,
        widest,
        average,
        row.optString("description"),
        row.getInt("confidence_score"),
        contributingIds);
  }

  private static TriggerLocation fromLocationRow(JSONObject row) {
    if ("time_span".equals(row.optString("type"))) {
      return new TimeSpanLocation(row.getLong("start_millis"), row.getLong("end_millis"));
    }
    return new UnspecifiedLocation(row.optString("label"));
  }

  private TriggerWarningEntry fromCommunityRow(
      JSONObject row, List<WarningReview> reviews) {
    final JSONObject categoryRow = row.getJSONObject("community_trigger_categories");
    final TriggerCategory category =
        categoryRow.optString("description").isBlank()
            ? new TriggerCategory(
                categoryRow.getString("name"), categoryRow.getString("display_name"))
            : TriggerCategory.community(
                categoryRow.getString("name"), categoryRow.getString("description"));
    final Long start = optionalLong(row, "start_seconds");
    final Long end = optionalLong(row, "end_seconds");
    return new TriggerWarningEntry(
        row.getString("id"),
        row.getString("media_id"),
        category,
        SeverityThreshold.valueOf(row.getString("severity")),
        spanFromSeconds(start, end),
        row.optString("description"),
        row.optString("author_id"),
        "community",
        reviews);
  }

  private Map<String, List<WarningReview>> readReviews(JSONArray warnings) {
    if (warnings.isEmpty()) {
      return Map.of();
    }
    final List<String> warningIds = new ArrayList<>();
    for (int index = 0; index < warnings.length(); index++) {
      warningIds.add(warnings.getJSONObject(index).getString("id"));
    }
    final JSONArray rows =
        getRows(
            COMMUNITY_REVIEWS
                + "?select=id,warning_id,reviewer_id,start_timing,end_timing,description_accuracy,"
                + "severity_accuracy&warning_id=in.("
                + String.join(",", warningIds)
                + ")&order=created_at,id");
    final Map<String, List<WarningReview>> result = new LinkedHashMap<>();
    for (int index = 0; index < rows.length(); index++) {
      final JSONObject row = rows.getJSONObject(index);
      result
          .computeIfAbsent(row.getString("warning_id"), unused -> new ArrayList<>())
          .add(
              new WarningReview(
                  row.getString("id"),
                  row.getString("warning_id"),
                  row.getString("reviewer_id"),
                  enumValue(row, "start_timing", TimingReview.class),
                  enumValue(row, "end_timing", TimingReview.class),
                  enumValue(row, "description_accuracy", AccuracyReview.class),
                  enumValue(row, "severity_accuracy", AccuracyReview.class)));
    }
    return result;
  }

  private static Object nullable(Enum<?> value) {
    return value == null ? JSONObject.NULL : value.name();
  }

  private static <E extends Enum<E>> E enumValue(JSONObject row, String key, Class<E> type) {
    return row.isNull(key) ? null : Enum.valueOf(type, row.getString(key));
  }

  private TriggerWarningEntry fromMovieWarning(Movie movie, MovieWarning warning) {
    final TriggerLocation location =
        warning.getStartMillis() == null || warning.getEndMillis() == null
            ? new UnspecifiedLocation()
            : new TimeSpanLocation(warning.getStartMillis(), warning.getEndMillis());
    return new TriggerWarningEntry(
        "external-" + movie.getId() + "-" + warning.getId(),
        movie.getId(),
        categoryMapper.mapCategory(warning.getTopicId(), warning.getTopicName()),
        severityFromProvider(warning.getSeverity()),
        location,
        warning.getDescription(),
        "doesthedogdie",
        "doesthedogdie",
        List.<WarningReview>of());
  }

  private JSONArray getRows(String path) {
    final HttpResponse<String> response = request("GET", path, null, null);
    return new JSONArray(response.body());
  }

  private HttpResponse<String> request(String method, String path, String body, String prefer) {
    try {
      final HttpResponse<String> response =
          http.request(method, "rest/v1/" + path, accessToken.get(), body, prefer);
      if (response.statusCode() < 200 || response.statusCode() >= 300) {
        throw new IllegalStateException(
            "Supabase timeline request failed with HTTP " + response.statusCode() + ".");
      }
      return response;
    } catch (IOException exception) {
      throw new IllegalStateException("Supabase timeline request failed.", exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Supabase timeline request was interrupted.", exception);
    }
  }

  private static TimeSpanLocation spanFromSeconds(Long start, Long end) {
    return start == null || end == null
        ? null
        : new TimeSpanLocation(Math.multiplyExact(start, 1000L), Math.multiplyExact(end, 1000L));
  }

  private static Long optionalLong(JSONObject row, String key) {
    return row.isNull(key) ? null : row.getLong(key);
  }

  private static SeverityThreshold severityFromProvider(Integer severity) {
    if (severity == null) {
      return SeverityThreshold.MEDIUM;
    }
    final SeverityThreshold[] levels = SeverityThreshold.values();
    return levels[Math.max(0, Math.min(levels.length - 1, severity - 1))];
  }

  private static String requireMediaId(String mediaId) {
    if (mediaId == null || mediaId.isBlank()) {
      throw new IllegalArgumentException("mediaId must not be blank.");
    }
    return mediaId;
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }
}
