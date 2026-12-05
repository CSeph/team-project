package data_access.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.supabase.SupabaseHttpClient;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.media.MediaTimelineState;
import entity.movie.Movie;
import entity.movie.MovieWarning;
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
import use_case.timeline.SmartWarningConsolidator;
import use_case.timeline.TriggerCategoryMapper;

/** Unit tests for {@link SupabaseTimelineDataAccess} combining community and API warnings. */
class SupabaseTimelineDataAccessTest {
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");
  private static final String COMMUNITY_WARNING =
      "[{\"id\":\"comm-1\",\"media_id\":\"m-1\",\"author_id\":\"alice\","
          + "\"description\":\"Fight in hallway\",\"severity\":\"MEDIUM\","
          + "\"start_seconds\":60,\"end_seconds\":90,"
          + "\"community_trigger_categories\":{\"name\":\"violence\","
          + "\"display_name\":\"Violence\",\"description\":\"\"}}]";

  private HttpServer server;
  private boolean timelineExists;
  private boolean outOfDate;
  private final List<JSONObject> storedWarnings = new ArrayList<>();

  @Test
  void combinesCommunityEntriesAndMovieWarningsIntoOneConsolidatedTimeline() {
    final SupabaseTimelineDataAccess dao = newDataAccess();

    final List<TriggerWarningEntry> raw = dao.getRawWarnings("m-1");
    assertEquals(2, raw.size());
    assertEquals("community", raw.get(0).getSource());
    assertEquals("doesthedogdie", raw.get(1).getSource());
    assertEquals(new TimeSpanLocation(60_000L, 90_000L), raw.get(0).getLocation());
    assertEquals(new TimeSpanLocation(65_000L, 95_000L), raw.get(1).getLocation());

    final List<ConsolidatedTriggerWarning> consolidated =
        new SmartWarningConsolidator().consolidate(raw);
    assertEquals(1, consolidated.size());

    dao.saveTimeline("m-1", consolidated);
    final MediaTimelineState saved = dao.getTimeline("m-1");
    assertNotNull(saved);
    assertFalse(saved.isOutOfDate());
    assertEquals(1, saved.getWarnings().size());
    assertEquals(consolidated.get(0).getId(), saved.getWarnings().get(0).getId());
    assertEquals(2, saved.getWarnings().get(0).getContributingWarningIds().size());
    assertEquals(
        new TimeSpanLocation(65_000L, 90_000L),
        saved.getWarnings().get(0).getLocation(LocationBound.TIGHTEST));
    assertEquals(
        new TimeSpanLocation(60_000L, 95_000L),
        saved.getWarnings().get(0).getLocation(LocationBound.WIDEST));
    assertTrue(saved.getWarnings().get(0).getLocation(LocationBound.AVERAGE).isSpecified());
    final ConsolidatedTriggerWarning selected =
        dao.getConsolidatedWarning(saved.getWarnings().get(0).getId());
    assertNotNull(selected);
    final List<TriggerWarningEntry> contributingEntries =
        dao.getEntriesByIds("m-1", selected.getContributingWarningIds());
    assertEquals(2, contributingEntries.size());
    assertEquals("comm-1", contributingEntries.get(0).getId());
    assertEquals("external-m-1-dtdd-1", contributingEntries.get(1).getId());

    storedWarnings.get(0).remove("location_variants");
    assertTrue(dao.getTimeline("m-1").isOutOfDate());

    dao.markTimelineOutOfDate("m-1");
    assertTrue(dao.getTimeline("m-1").isOutOfDate());
  }

  @AfterEach
  void stopServer() {
    if (server != null) {
      server.stop(0);
    }
  }

  private SupabaseTimelineDataAccess newDataAccess() {
    try {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    } catch (IOException exception) {
      throw new IllegalStateException("Could not start the Supabase test server.", exception);
    }
    server.createContext("/rest/v1/community_trigger_warnings", this::communityWarnings);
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
        id -> movie,
        () -> "test-token",
        () -> "d7c69d2f-9e1a-4792-9a42-529793557022");
  }

  private void communityWarnings(HttpExchange exchange) throws IOException {
    respond(exchange, 200, COMMUNITY_WARNING);
  }

  private void timelineRows(HttpExchange exchange) throws IOException {
    if ("GET".equals(exchange.getRequestMethod())) {
      respond(
          exchange,
          200,
          timelineExists ? "[{\"out_of_date\":" + outOfDate + "}]" : "[]");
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
