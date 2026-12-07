package data_access.trigger_warning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import data_access.profile.CommunityActivity;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

/** Reading the signed-in user's own warnings and reviews for the profile page. */
class SupabaseMyCommunityActivityTest {

  private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
  private static final String KEY = "sb_publishable_test";

  @Test
  void fallsBackToNamedWarningsInTheDisplayViewUntilTheOwnerFunctionExists() throws IOException {
    final AtomicReference<String> query = new AtomicReference<>();
    final HttpServer server = server();
    server.createContext(
        "/rest/v1/community_warning_display",
        exchange -> {
          query.set(exchange.getRequestURI().getRawQuery());
          final JSONObject row =
              new JSONObject()
                  .put("id", "w1")
                  .put("media_id", "42")
                  .put("author_id", ALICE.toString())
                  .put("description", "Shower scene")
                  .put("severity", "HIGH")
                  .put("start_seconds", 52)
                  .put("end_seconds", 70)
                  .put("created_at", "2026-12-01T10:00:00Z")
                  .put(
                      "community_trigger_categories",
                      new JSONObject().put("name", "blood").put("display_name", "Blood"));
          respond(exchange, query.get().contains("offset=0") ? "[" + row + "]" : "[]");
        });
    server.start();
    try {
      final List<CommunityActivity> mine = dao(server).findMyWarnings();

      assertTrue(query.get().contains("author_id=eq." + ALICE));
      assertEquals(1, mine.size());
      assertEquals("42", mine.get(0).getMovieId());
      assertEquals("Added a Blood warning at 0:52-1:10", mine.get(0).getNote());
      assertEquals(Instant.parse("2026-12-01T10:00:00Z"), mine.get(0).getWhen());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void myAnonymousWarningsComeFromTheOwnerOnlyFunction() throws IOException {
    final HttpServer server = server();
    server.createContext(
        "/rest/v1/rpc/community_my_warnings",
        exchange -> {
          final JSONObject row =
              new JSONObject()
                  .put("id", "w2")
                  .put("media_id", "7")
                  .put("author_id", ALICE.toString())
                  .put("description", "Hidden needle scene")
                  .put("severity", "LOW")
                  .put("start_seconds", 5)
                  .put("end_seconds", 20)
                  .put("is_anonymous", true)
                  .put("created_at", "2026-12-03T10:00:00Z")
                  .put(
                      "community_trigger_categories",
                      new JSONObject().put("name", "needles").put("display_name", "Needles"));
          respond(
              exchange,
              exchange.getRequestURI().getRawQuery().contains("offset=0") ? "[" + row + "]" : "[]");
        });
    server.start();
    try {
      final List<CommunityActivity> mine = dao(server).findMyWarnings();

      assertEquals(1, mine.size());
      assertEquals("Added a Needles warning at 0:05-0:20 (anonymous)", mine.get(0).getNote());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void myReviewsComeFromTheOwnReviewsFunctionAndReadAsWords() throws IOException {
    final HttpServer server = server();
    server.createContext(
        "/rest/v1/rpc/community_my_warning_reviews",
        exchange -> {
          final JSONArray rows = new JSONArray();
          if (exchange.getRequestURI().getRawQuery().contains("offset=0")) {
            rows.put(
                new JSONObject()
                    .put("warning_id", "w9")
                    .put("media_id", "7")
                    .put("reviewed_at", "2026-12-02T10:00:00Z")
                    .put("category_display_name", "Spiders")
                    .put("start_seconds", 3725)
                    .put("start_review", "TOO_EARLY")
                    .put("end_review", JSONObject.NULL)
                    .put("description_review", "ACCURATE")
                    .put("severity_review", JSONObject.NULL));
          }
          respond(exchange, rows.toString());
        });
    server.start();
    try {
      final List<CommunityActivity> mine = dao(server).findMyReviews();

      assertEquals(1, mine.size());
      assertEquals("7", mine.get(0).getMovieId());
      assertEquals(
          "Reviewed a Spiders warning at 1:02:05: start time too early, description accurate",
          mine.get(0).getNote());
    } finally {
      server.stop(0);
    }
  }

  private static HttpServer server() throws IOException {
    return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
  }

  private static SupabaseCommunityWarningDataAccessObject dao(HttpServer server) {
    return new SupabaseCommunityWarningDataAccessObject(
        URI.create("http://127.0.0.1:" + server.getAddress().getPort()), KEY, ALICE, () -> "token");
  }

  private static void respond(HttpExchange exchange, String body) throws IOException {
    final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    try {
      exchange.sendResponseHeaders(200, bytes.length);
      exchange.getResponseBody().write(bytes);
    } finally {
      exchange.close();
    }
  }
}
