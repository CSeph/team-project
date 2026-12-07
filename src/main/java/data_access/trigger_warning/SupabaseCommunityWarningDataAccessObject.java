package data_access.trigger_warning;

import data_access.profile.CommunityActivity;
import data_access.profile.MyCommunityActivitySource;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerCategoryCatalog;
import entity.TriggerWarning;
import entity.WarningComment;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.comment_on_warning.CommentOnWarningDataAccessInterface;
import use_case.community.CommunityWarningQueries;
import use_case.create_category.CreateCategoryDataAccessInterface;
import use_case.submit_warning.SubmitWarningDataAccessInterface;

/**
 * Stores community reports using one authenticated Supabase account.
 *
 * <ul>
 *   <li>Input: existing community use cases supply categories, warnings, and comments.
 *   <li>Action: sends authenticated requests through the existing community storage ports.
 *   <li>Output: confirmed writes or readable records return to those use cases.
 * </ul>
 *
 * <p>SOLID: DIP implements application-owned interfaces. Pattern: Repository Adapter.
 */
public final class SupabaseCommunityWarningDataAccessObject
    implements MyCommunityActivitySource,
        SubmitWarningDataAccessInterface,
        CreateCategoryDataAccessInterface,
        CommentOnWarningDataAccessInterface,
        CommunityWarningQueries {
  private static final Duration TIMEOUT = Duration.ofSeconds(10);
  private static final int PAGE_SIZE = 100;
  private static final String CATEGORIES = "community_trigger_categories";
  private static final String WARNINGS = "community_trigger_warnings";
  private static final String COMMENTS = "community_warning_comments";

  private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
  private final URI endpoint;
  private final String publishableKey;
  private final String userId;
  private final Supplier<String> accessToken;
  private volatile List<TriggerCategory> categoryCache;

  /**
   * Captures the owner while allowing its token to be refreshed by account composition.
   *
   * <ul>
   *   <li>Input: composition supplies the project, public key, owner UUID, and token source.
   *   <li>Action: validates the destination and retains the authenticated owner's identity.
   *   <li>Output: existing warning forms receive the community storage interfaces.
   * </ul>
   *
   * <p>SOLID: ISP receives only the needed authentication fields. Pattern: Adapter.
   *
   * @param projectUrl project HTTPS origin, or loopback HTTP for isolated tests
   * @param publishableKey public Supabase client key
   * @param userId captured Auth UUID used for author validation
   * @param accessToken token supplier which rejects a different current account
   */
  public SupabaseCommunityWarningDataAccessObject(
      URI projectUrl, String publishableKey, UUID userId, Supplier<String> accessToken) {
    String host = projectUrl.getHost();
    boolean local = "localhost".equals(host) || "127.0.0.1".equals(host);
    if (host == null
        || projectUrl.getUserInfo() != null
        || projectUrl.getQuery() != null
        || projectUrl.getFragment() != null
        || (projectUrl.getPath() != null
            && !projectUrl.getPath().isEmpty()
            && !"/".equals(projectUrl.getPath()))
        || !("https".equals(projectUrl.getScheme())
            || (local && "http".equals(projectUrl.getScheme())))) {
      throw new IllegalArgumentException("Use an HTTPS Supabase project URL.");
    }
    this.endpoint = projectUrl.resolve("/rest/v1/");
    if (publishableKey == null || !publishableKey.startsWith("sb_publishable_")) {
      throw new IllegalArgumentException("A Supabase publishable key is required.");
    }
    this.publishableKey = publishableKey;
    this.userId = userId.toString();
    this.accessToken = Objects.requireNonNull(accessToken);
  }

  @Override
  public List<TriggerCategory> listCategories() {
    List<TriggerCategory> cached = categoryCache;
    if (cached != null) {
      return cached;
    }
    synchronized (this) {
      if (categoryCache == null) {
        final List<TriggerCategory> databaseCategories =
            read(CATEGORIES, "select=name,display_name,description&order=name", this::category);
        categoryCache = TriggerCategoryCatalog.replaceFromDatabase(databaseCategories);
      }
      return categoryCache;
    }
  }

  @Override
  public Optional<TriggerCategory> findCategoryByName(String name) {
    if (name == null || name.isBlank()) {
      return Optional.empty();
    }
    return listCategories().stream()
        .filter(category -> category.getName().equalsIgnoreCase(name.strip()))
        .findFirst();
  }

  @Override
  public boolean addCategoryIfAbsent(TriggerCategory category) {
    JSONObject body =
        new JSONObject()
            .put("name", category.getName())
            .put("display_name", category.getDisplayName())
            .put("description", category.getDescription());
    return insert(CATEGORIES, body, "23505");
  }

  @Override
  public void saveWarning(TriggerWarning warning) {
    insert(WARNINGS, warningBody(warning), null);
  }

  /**
   * Saves the warning unless a warning with the same ID is already stored.
   *
   * @param warning the warning to save
   * @return true if it was inserted, false if that ID was already saved
   */
  public boolean saveWarningIfAbsent(TriggerWarning warning) {
    return insert(WARNINGS, warningBody(warning), "23505");
  }

  private JSONObject warningBody(TriggerWarning warning) {
    requireAuthor(warning.getAuthorId());
    // The database sets the author from the signed-in session.
    JSONObject body =
        new JSONObject()
            .put("id", warning.getId())
            .put("media_id", warning.getMediaId())
            .put("category_name", warning.getCategory().getName())
            .put("description", warning.getDescription())
            .put("severity", warning.getSeverity().name())
            .put("start_seconds", warning.getStartSeconds())
            .put("end_seconds", warning.getEndSeconds())
            .put("contains_spoilers", warning.containsSpoilers());
    if (warning.isAnonymous()) {
      body.put("is_anonymous", true);
    }
    return body;
  }

  @Override
  public List<TriggerWarning> findWarningsByMediaId(String mediaId) {
    String filter = "&order=created_at,id&media_id=" + equalTo(mediaId);
    try {
      return read("community_warning_display", "select=*" + filter, this::decodeWarning);
    } catch (DisplayViewUnavailable error) {
      return readLegacyWarnings(mediaId);
    }
  }

  private List<TriggerWarning> readLegacyWarnings(String mediaId) {
    String query =
        "select=id,media_id,author_id,description,severity,"
            + "start_seconds,end_seconds,contains_spoilers,"
            + CATEGORIES
            + "(name,display_name,description)&order=created_at,id&media_id="
            + equalTo(mediaId);
    String withAuthorName = query.replace("select=", "select=community_author_name,");
    Function<JSONObject, TriggerWarning> decode = this::decodeWarning;
    try {
      return read(WARNINGS, withAuthorName, decode);
    } catch (AuthorNameUnavailable error) {
      return read(WARNINGS, query, decode);
    }
  }

  @Override
  public boolean addCommentIfWarningExists(WarningComment comment) {
    requireAuthor(comment.getAuthorId());
    return insert(
        COMMENTS,
        new JSONObject().put("warning_id", comment.getWarningId()).put("text", comment.getText()),
        "23503");
  }

  @Override
  public List<WarningComment> findCommentsByWarningId(String warningId) {
    return read(
        COMMENTS,
        "select=warning_id,author_id,text&order=created_at,id&warning_id=" + equalTo(warningId),
        row ->
            new WarningComment(
                row.getString("warning_id"), row.getString("author_id"), row.getString("text")));
  }

  /** Records one accuracy review per signed-in account and warning. */
  public void saveAccuracyReview(
      String warningId, Enum<?> start, Enum<?> end, Enum<?> description, Enum<?> severity) {
    if (start == null && end == null && description == null && severity == null) {
      throw new IllegalArgumentException("Select at least one answer.");
    }
    JSONObject body = new JSONObject().put("warning_id", warningId);
    putAnswer(body, "start_review", start);
    putAnswer(body, "end_review", end);
    putAnswer(body, "description_review", description);
    putAnswer(body, "severity_review", severity);
    if (!insert("community_warning_reviews", body, "23505")) {
      throw new IllegalArgumentException("You have already reviewed this warning.");
    }
  }

  private static void putAnswer(JSONObject body, String key, Enum<?> answer) {
    if (answer != null) {
      body.put(key, answer.name());
    }
  }

  /** Maps the public warning record and discards identity on anonymous responses. */
  private TriggerWarning decodeWarning(JSONObject row) {
    boolean anonymous = row.optBoolean("is_anonymous");
    return new TriggerWarning(
        row.getString("id"),
        row.getString("media_id"),
        anonymous ? "" : row.optString("author_id", ""),
        category(row.getJSONObject(CATEGORIES)),
        seconds(row, "start_seconds"),
        seconds(row, "end_seconds"),
        row.getString("description"),
        SeverityThreshold.valueOf(row.getString("severity")),
        row.optBoolean("contains_spoilers"),
        anonymous ? null : row.optString("community_author_name", null),
        anonymous,
        row.isNull("created_at")
            ? null
            : java.time.OffsetDateTime.parse(row.getString("created_at")).toInstant(),
        seconds(row, "movies_reviewed"),
        seconds(row, "likes_received"));
  }

  /**
   * Loads every warning the signed-in account added, anonymous ones included, newest first.
   *
   * <p>The warnings table hides anonymous rows from everyone, so this calls the owner-only {@code
   * community_my_warnings} function, which returns the caller's own rows and nobody else's. Until
   * that function is installed, it falls back to the display view, which only has named warnings.
   *
   * @return one activity per warning
   */
  @Override
  public List<CommunityActivity> findMyWarnings() {
    try {
      return read(
          "rpc/community_my_warnings",
          "order=created_at.desc,id",
          row -> warningActivity(decodeWarning(row)));
    } catch (IllegalStateException ownerFunctionMissing) {
      return read(
          "community_warning_display",
          "select=*&order=created_at.desc,id&author_id=" + equalTo(userId),
          row -> warningActivity(decodeWarning(row)));
    }
  }

  /**
   * Loads the accuracy reviews the signed-in account gave, newest first.
   *
   * <p>The review table only allows inserts, so this calls the {@code community_my_warning_reviews}
   * function, which returns the caller's own reviews and nobody else's.
   *
   * @return one activity per review
   */
  @Override
  public List<CommunityActivity> findMyReviews() {
    return read(
        "rpc/community_my_warning_reviews",
        "order=reviewed_at.desc,warning_id",
        SupabaseCommunityWarningDataAccessObject::reviewActivity);
  }

  private static CommunityActivity warningActivity(TriggerWarning warning) {
    final String note =
        "Added a "
            + warning.getCategory().getDisplayName()
            + " warning"
            + timeRange(warning.getStartSeconds(), warning.getEndSeconds())
            + (warning.isAnonymous() ? " (anonymous)" : "");
    return new CommunityActivity(warning.getCreatedAt(), warning.getMediaId(), note);
  }

  private static CommunityActivity reviewActivity(JSONObject row) {
    final List<String> answers = new ArrayList<>();
    addAnswer(answers, "start time", row.optString("start_review", ""));
    addAnswer(answers, "end time", row.optString("end_review", ""));
    addAnswer(answers, "description", row.optString("description_review", ""));
    addAnswer(answers, "severity", row.optString("severity_review", ""));
    final String category = row.optString("category_display_name", "");
    final String warning =
        category.isBlank()
            ? "a warning"
            : "a " + category + " warning" + timeRange(seconds(row, "start_seconds"), null);
    final Instant when =
        row.isNull("reviewed_at")
            ? null
            : OffsetDateTime.parse(row.getString("reviewed_at")).toInstant();
    return new CommunityActivity(
        when, row.getString("media_id"), "Reviewed " + warning + ": " + String.join(", ", answers));
  }

  /** Turns a stored answer such as TOO_EARLY into words such as "start time too early". */
  private static void addAnswer(List<String> answers, String label, String code) {
    if (code.isBlank()) {
      return;
    }
    final String words;
    switch (code) {
      case "GOOD":
      case "ACCURATE":
        words = "accurate";
        break;
      case "INACCURATE":
        words = "inaccurate";
        break;
      default:
        words = code.toLowerCase(Locale.ROOT).replace('_', ' ');
    }
    answers.add(label + " " + words);
  }

  /** Formats " at 0:52-1:10", " at 0:52", or nothing when the start time is unknown. */
  private static String timeRange(Integer start, Integer end) {
    if (start == null) {
      return "";
    }
    return " at " + clock(start) + (end == null ? "" : "-" + clock(end));
  }

  private static String clock(int totalSeconds) {
    final int hours = totalSeconds / 3600;
    final int minutes = totalSeconds % 3600 / 60;
    final int seconds = totalSeconds % 60;
    return hours > 0
        ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        : String.format(Locale.ROOT, "%d:%02d", minutes, seconds);
  }

  /** Checks ownership without exposing the account behind an anonymous warning. */
  public boolean ownsWarning(String warningId) {
    return warningAction("community_owns_warning", warningId);
  }

  /** Deletes a warning and its dependent feedback if the active account owns it. */
  public boolean deleteOwnWarning(String warningId) {
    return warningAction("community_delete_own_warning", warningId);
  }

  private boolean warningAction(String operation, String warningId) {
    String body = new JSONObject().put("report_id", warningId).toString();
    HttpResponse<String> response =
        send(
            request("rpc/" + operation)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build());
    if (response.statusCode() != 200) {
      throw failure(response);
    }
    if ("true".equals(response.body().strip())) {
      return true;
    }
    if ("false".equals(response.body().strip())) {
      return false;
    }
    throw new IllegalStateException("Supabase returned an invalid warning action result.");
  }

  /**
   * Records a like under the signed-in account.
   *
   * @param warningId the warning receiving the like
   * @return true if a new like was saved, or false if the account already liked the warning
   */
  public boolean likeWarning(String warningId) {
    return insert(
        "community_warning_likes", new JSONObject().put("warning_id", warningId), "23505");
  }

  private TriggerCategory category(JSONObject row) {
    String name = row.getString("name");
    return row.isNull("description")
        ? new TriggerCategory(name, row.getString("display_name"))
        : TriggerCategory.community(name, row.getString("description"));
  }

  private static Integer seconds(JSONObject row, String key) {
    return row.isNull(key) ? null : row.getInt(key);
  }

  private static String equalTo(String value) {
    return "eq." + URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }

  /** Checks that the submission matches the active Supabase account. */
  private void requireAuthor(String authorId) {
    if (!userId.equals(authorId)) {
      throw new IllegalArgumentException("The author must match the signed-in Supabase user.");
    }
  }

  private <T> List<T> read(String table, String query, Function<JSONObject, T> decode) {
    List<T> result = new ArrayList<>();
    while (true) {
      HttpResponse<String> response =
          send(
              request(table + "?" + query + "&limit=" + PAGE_SIZE + "&offset=" + result.size())
                  .GET()
                  .build());
      if (response.statusCode() != 200) {
        if (response.statusCode() == 404 && "community_warning_display".equals(table)) {
          throw new DisplayViewUnavailable();
        }
        if (response.statusCode() == 400
            && query.startsWith("select=community_author_name,")
            && hasErrorCode(response, "42703")) {
          throw new AuthorNameUnavailable();
        }
        throw failure(response);
      }
      final JSONArray page;
      try {
        page = new JSONArray(response.body());
        for (int index = 0; index < page.length(); index++) {
          result.add(decode.apply(page.getJSONObject(index)));
        }
      } catch (JSONException | IllegalArgumentException | java.time.DateTimeException error) {
        throw new IllegalStateException("Supabase returned invalid Community data.", error);
      }
      if (page.length() < PAGE_SIZE) {
        return List.copyOf(result);
      }
    }
  }

  private boolean insert(String table, JSONObject body, String conflictCode) {
    HttpResponse<String> response =
        send(
            request(table)
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal,missing=default")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build());
    if (response.statusCode() == 201) {
      return true;
    }
    if (response.statusCode() == 409 && conflictCode != null) {
      try {
        if (conflictCode.equals(new JSONObject(response.body()).optString("code"))) {
          return false;
        }
      } catch (JSONException error) {
        throw failure(response);
      }
    }
    throw failure(response);
  }

  private HttpRequest.Builder request(String resource) {
    String token = accessToken.get();
    if (token == null || token.isBlank()) {
      throw new IllegalStateException("Sign in to Supabase to access Community warnings.");
    }
    if (token.chars().anyMatch(value -> value <= 32 || value > 126)) {
      throw new IllegalStateException("The Community account session is invalid. Sign in again.");
    }
    return HttpRequest.newBuilder(endpoint.resolve(resource))
        .timeout(TIMEOUT)
        .header("apikey", publishableKey)
        .header("Authorization", "Bearer " + token);
  }

  private HttpResponse<String> send(HttpRequest request) {
    try {
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (IOException error) {
      throw new UncheckedIOException("Could not reach Supabase.", error);
    } catch (InterruptedException error) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Supabase request was interrupted.", error);
    }
  }

  private static final class DisplayViewUnavailable extends IllegalStateException {}

  private static final class AuthorNameUnavailable extends IllegalStateException {}

  private static boolean hasErrorCode(HttpResponse<String> response, String code) {
    try {
      return code.equals(new JSONObject(response.body()).optString("code"));
    } catch (JSONException error) {
      return false;
    }
  }

  private static IllegalStateException failure(HttpResponse<String> response) {
    return new IllegalStateException(
        "Supabase Community request failed (HTTP " + response.statusCode() + ").");
  }
}
