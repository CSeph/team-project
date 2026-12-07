package data_access.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.supabase.SupabaseHttpClient;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.media.MediaTimelineState;
import entity.movie.Movie;
import entity.movie.MovieWarning;
import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.LocationBound;
import entity.warning.TriggerWarningEntry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.timeline.SmartWarningConsolidator;
import use_case.timeline.TriggerCategoryMapper;

/** Unit tests for {@link SupabaseTimelineDataAccess} combining community and API warnings. */
class SupabaseTimelineDataAccessTest {
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");
  private static final String COMMUNITY_WARNING_ID = "de45ab23-7db7-47d1-80b5-6a8c499d521c";
  private static final String COMMUNITY_WARNING =
      "[{\"id\":\""
          + COMMUNITY_WARNING_ID
          + "\",\"media_id\":\"m-1\",\"author_id\":\"alice\","
          + "\"description\":\"Fight in hallway\",\"severity\":\"MEDIUM\","
          + "\"start_seconds\":60,\"end_seconds\":90,"
          + "\"community_trigger_categories\":{\"name\":\"violence\","
          + "\"display_name\":\"Violence\",\"description\":\"\"}}]";

  private HttpServer server;
  private boolean timelineExists;
  private boolean outOfDate;
  private int communityStatus = 200;
  private String communityRows = COMMUNITY_WARNING;
  private String communityQuery;
  private int movieReads;
  private final List<JSONObject> storedWarnings = new ArrayList<>();
  private final List<JSONObject> storedReviews = new ArrayList<>();

  /** Checks that opening a movie reads reports from every author and includes new reports. */
  @Test
  void readsCurrentMovieReportsFromAllAuthorsWithoutAnAccountFilter() {
    final JSONArray rows = new JSONArray(COMMUNITY_WARNING);
    rows.put(
        new JSONObject(rows.getJSONObject(0).toString())
            .put("id", "bob-report")
            .put("author_id", "bob"));
    communityRows = rows.toString();
    final SupabaseTimelineDataAccess dao = newDataAccess();

    final List<TriggerWarningEntry> reports = dao.getRawWarnings("m-1");

    assertEquals(3, reports.size());
    assertEquals("alice", reports.get(0).getAuthorId());
    assertEquals("bob", reports.get(1).getAuthorId());
    assertTrue(communityQuery.contains("media_id=eq.m-1"));
    assertFalse(communityQuery.contains("author_id=eq."));

    rows.put(
        new JSONObject(rows.getJSONObject(0).toString())
            .put("id", "carol-report")
            .put("author_id", "carol"));
    communityRows = rows.toString();
    assertEquals(4, dao.getRawWarnings("m-1").size());
  }

  /** Checks that a guest can still see API reports when community reads require sign-in. */
  @ParameterizedTest
  @ValueSource(ints = {401, 403})
  void guestRetainsProviderWarningsWhenCommunityAccessRequiresSignIn(int status) {
    communityStatus = status;
    final SupabaseTimelineDataAccess dao = newDataAccess(null);

    final List<TriggerWarningEntry> reports = dao.getRawWarnings("m-1");

    assertEquals(1, reports.size());
    assertEquals("doesthedogdie", reports.get(0).getSource());
    assertEquals(1, movieReads);
  }

  /** Checks that rejected signed-in sessions produce an error instead of an incomplete timeline. */
  @ParameterizedTest
  @ValueSource(ints = {401, 403})
  void signedInCommunityAccessFailuresRemainVisible(int status) {
    communityStatus = status;
    final SupabaseTimelineDataAccess dao = newDataAccess();

    final IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> dao.getRawWarnings("m-1"));

    assertTrue(error.getMessage().contains("HTTP " + status));
    assertEquals(0, movieReads);
  }

  /** Checks that a guest's unexpected backend failure is reported rather than hidden. */
  @Test
  void guestBackendFailureIsNotTreatedAsMissingCommunityPermission() {
    communityStatus = 500;
    final SupabaseTimelineDataAccess dao = newDataAccess(null);

    final IllegalStateException error =
        assertThrows(IllegalStateException.class, () -> dao.getRawWarnings("m-1"));

    assertTrue(error.getMessage().contains("HTTP 500"));
    assertEquals(0, movieReads);
  }

  @Test
  void combinesCommunityEntriesAndMovieWarningsIntoOneConsolidatedTimeline() {
    final SupabaseTimelineDataAccess dao = newDataAccess();

    final List<TriggerWarningEntry> raw = dao.getRawWarnings("m-1");
    assertEquals(2, raw.size());
    assertEquals("community", raw.get(0).getSource());
    assertEquals("doesthedogdie", raw.get(1).getSource());
    assertEquals(new TimeSpanLocation(60_000L, 90_000L), raw.get(0).getLocation());
    assertFalse(raw.get(1).getLocation().isSpecified());

    final List<ConsolidatedTriggerWarning> consolidated =
        new SmartWarningConsolidator().consolidate(raw);
    assertEquals(2, consolidated.size());

    dao.saveTimeline("m-1", consolidated);
    final MediaTimelineState saved = dao.getTimeline("m-1");
    assertNotNull(saved);
    assertFalse(saved.isOutOfDate());
    assertEquals(2, saved.getWarnings().size());
    final ConsolidatedTriggerWarning communityWarning =
        saved.getWarnings().stream()
            .filter(warning -> warning.getContributingWarningIds().contains(COMMUNITY_WARNING_ID))
            .findFirst()
            .orElseThrow();
    assertEquals(1, communityWarning.getContributingWarningIds().size());
    assertEquals(
        new TimeSpanLocation(60_000L, 90_000L),
        communityWarning.getLocation(LocationBound.TIGHTEST));
    assertTrue(communityWarning.getLocation(LocationBound.AVERAGE).isSpecified());
    final ConsolidatedTriggerWarning selected =
        dao.getConsolidatedWarning(communityWarning.getId());
    assertNotNull(selected);
    final List<TriggerWarningEntry> contributingEntries =
        dao.getEntriesByIds("m-1", selected.getContributingWarningIds());
    assertEquals(1, contributingEntries.size());
    assertEquals(COMMUNITY_WARNING_ID, contributingEntries.get(0).getId());

    storedWarnings.get(0).remove("location_variants");
    assertTrue(dao.getTimeline("m-1").isOutOfDate());

    dao.markTimelineOutOfDate("m-1");
    assertTrue(dao.getTimeline("m-1").isOutOfDate());
  }

  @Test
  void savesAndLoadsReviewsForIndividualCommunityReports() {
    final SupabaseTimelineDataAccess dao = newDataAccess();
    final WarningReview review =
        new WarningReview(
            "review-1",
            COMMUNITY_WARNING_ID,
            "d7c69d2f-9e1a-4792-9a42-529793557022",
            TimingReview.GOOD,
            TimingReview.TOO_LATE,
            AccuracyReview.ACCURATE,
            null);

    dao.saveReview(review);
    final TriggerWarningEntry communityEntry = dao.getRawWarnings("m-1").get(0);

    assertEquals(1, communityEntry.getReviews().size());
    assertEquals(COMMUNITY_WARNING_ID, communityEntry.getReviews().get(0).getWarningEntryId());
    assertEquals(TimingReview.GOOD, communityEntry.getReviews().get(0).getStartTiming());
    assertEquals(TimingReview.TOO_LATE, communityEntry.getReviews().get(0).getEndTiming());
    assertEquals(
        AccuracyReview.ACCURATE, communityEntry.getReviews().get(0).getDescriptionAccuracy());
    assertNull(communityEntry.getReviews().get(0).getSeverityAccuracy());
  }

  @Test
  void rebuildsUserSubmittedWarningDetailsWhenTheOptionalCacheIsMissing() {
    final SupabaseTimelineDataAccess dao = newDataAccess();

    final ConsolidatedTriggerWarning warning =
        dao.getConsolidatedWarning("consolidated-" + COMMUNITY_WARNING_ID);

    assertNotNull(warning);
    assertEquals(COMMUNITY_WARNING_ID, warning.getContributingWarningIds().get(0));
    assertEquals("Fight in hallway", warning.getDescription());
    assertEquals(warning.getId(), dao.getConsolidatedWarning(COMMUNITY_WARNING_ID).getId());
    final List<TriggerWarningEntry> entries =
        dao.getEntriesByIds(warning.getMediaId(), warning.getContributingWarningIds());
    assertEquals(1, entries.size());
    assertEquals("community", entries.get(0).getSource());
  }

  @AfterEach
  void stopServer() {
    if (server != null) {
      server.stop(0);
    }
  }

  private SupabaseTimelineDataAccess newDataAccess() {
    return newDataAccess("test-token");
  }

  private SupabaseTimelineDataAccess newDataAccess(String token) {
    try {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    } catch (IOException exception) {
      throw new IllegalStateException("Could not start the Supabase test server.", exception);
    }
    server.createContext("/rest/v1/community_trigger_warnings", this::communityWarnings);
    server.createContext("/rest/v1/community_warning_reviews", this::warningReviews);
    server.createContext("/rest/v1/media_timelines", this::timelineRows);
    server.createContext("/rest/v1/consolidated_warnings", this::consolidatedRows);
    server.start();

    final SupabaseHttpClient http =
        new SupabaseHttpClient(
            "http://127.0.0.1:" + server.getAddress().getPort(), "sb_publishable_test");
    final Movie movie =
        new Movie(
            "m-1",
            "Sample Action",
            2022,
            null,
            List.of("Action"),
            7.5,
            "Overview",
            java.util.Map.of(),
            List.of(
                new MovieWarning(
                    "dtdd-1",
                    "violence",
                    "Physical violence",
                    "Hallway fight scene",
                    65_000L,
                    95_000L,
                    2)),
            null);
    final TriggerCategoryMapper mapper =
        new RuleBasedTriggerCategoryMapper(List.of(VIOLENCE, TriggerCategory.OTHER));
    return new SupabaseTimelineDataAccess(
        http,
        mapper,
        id -> {
          movieReads++;
          return movie;
        },
        () -> token,
        () -> token == null ? null : "d7c69d2f-9e1a-4792-9a42-529793557022");
  }

  private void communityWarnings(HttpExchange exchange) throws IOException {
    communityQuery = exchange.getRequestURI().getRawQuery();
    respond(exchange, communityStatus, communityRows);
  }

  private void warningReviews(HttpExchange exchange) throws IOException {
    if ("GET".equals(exchange.getRequestMethod())) {
      respond(exchange, 200, new JSONArray(storedReviews).toString());
      return;
    }
    final JSONObject body =
        new JSONObject(
            new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    // Mirrors the real table: reviewer_id comes from the session, never from the request body.
    assertFalse(body.has("reviewer_id"));
    storedReviews.clear();
    storedReviews.add(
        new JSONObject()
            .put("warning_id", body.getString("warning_id"))
            .put("reviewer_id", "d7c69d2f-9e1a-4792-9a42-529793557022")
            .put("start_review", body.get("start_review"))
            .put("end_review", body.get("end_review"))
            .put("description_review", body.get("description_review"))
            .put("severity_review", body.get("severity_review")));
    respond(exchange, 201, "[]");
  }

  private void timelineRows(HttpExchange exchange) throws IOException {
    if ("GET".equals(exchange.getRequestMethod())) {
      respond(exchange, 200, timelineExists ? "[{\"out_of_date\":" + outOfDate + "}]" : "[]");
      return;
    }
    final String body =
        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    final JSONArray rows = new JSONArray(body);
    timelineExists = true;
    outOfDate = rows.getJSONObject(0).getBoolean("out_of_date");
    respond(exchange, 201, "[]");
  }

  private void consolidatedRows(HttpExchange exchange) throws IOException {
    if ("GET".equals(exchange.getRequestMethod())) {
      respond(exchange, 200, new JSONArray(storedWarnings).toString());
    } else if ("DELETE".equals(exchange.getRequestMethod())) {
      storedWarnings.clear();
      respond(exchange, 204, "");
    } else {
      final String body =
          new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
      final JSONArray rows = new JSONArray(body);
      for (int index = 0; index < rows.length(); index++) {
        storedWarnings.add(rows.getJSONObject(index));
      }
      respond(exchange, 201, "[]");
    }
  }

  private static void respond(HttpExchange exchange, int status, String body) throws IOException {
    final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    if (status == 204) {
      exchange.sendResponseHeaders(status, -1);
    } else {
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(status, bytes.length);
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }
}
