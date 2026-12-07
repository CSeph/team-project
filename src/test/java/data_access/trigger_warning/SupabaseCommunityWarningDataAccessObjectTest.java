package data_access.trigger_warning;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SupabaseCommunityWarningDataAccessObjectTest {
  private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
  private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
  private static final String KEY = "sb_publishable_test";

  @Test
  void writesUsingAuthorsSessionAndReadsUsingOtherUsersSession() throws IOException {
    AtomicReference<JSONObject> stored = new AtomicReference<>();
    AtomicReference<String> writerAuth = new AtomicReference<>();
    AtomicReference<String> readerAuth = new AtomicReference<>();
    AtomicReference<String> filter = new AtomicReference<>();
    AtomicReference<String> key = new AtomicReference<>();
    HttpServer server = server();
    server.createContext(
        "/rest/v1/community_trigger_warnings",
        exchange -> {
          key.set(exchange.getRequestHeaders().getFirst("apikey"));
          String auth = exchange.getRequestHeaders().getFirst("Authorization");
          if (exchange.getRequestMethod().equals("POST")) {
            writerAuth.set(auth);
            JSONObject body =
                new JSONObject(
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            stored.set(body);
            respond(exchange, 201, "");
          } else {
            readerAuth.set(auth);
            String query = exchange.getRequestURI().getRawQuery();
            filter.set(query);
            JSONObject row =
                new JSONObject(stored.get().toString())
                    .put("author_id", ALICE.toString())
                    .put("community_author_name", "Alice")
                    .put(
                        "community_trigger_categories",
                        new JSONObject().put("name", "violence").put("display_name", "Violence"));
            respond(exchange, 200, query.endsWith("offset=0") ? "[" + row + "]" : "[]");
          }
        });
    server.start();
    try {
      var alice = dao(server, ALICE, "alice-token");
      var bob = dao(server, BOB, "bob-token");
      var warning =
          new TriggerWarning(
              UUID.randomUUID().toString(),
              "movie / 42",
              ALICE.toString(),
              new TriggerCategory("violence", "Violence"),
              null,
              null,
              "Warning description",
              SeverityThreshold.HIGH);

      assertThrows(IllegalArgumentException.class, () -> bob.saveWarning(warning));
      alice.saveWarning(warning);
      final TriggerWarning shared = bob.findWarningsByMediaId(warning.getMediaId()).get(0);

      assertEquals(KEY, key.get());
      assertEquals("Bearer alice-token", writerAuth.get());
      assertEquals("Bearer bob-token", readerAuth.get());
      assertTrue(filter.get().contains("media_id=eq.movie%20%2F%2042"));
      assertFalse(stored.get().has("author_id"));
      assertEquals(warning.getId(), shared.getId());
      assertEquals(warning.getAuthorId(), shared.getAuthorId());
      assertEquals("Alice", shared.getAuthorName());
      assertEquals(SeverityThreshold.HIGH, shared.getSeverity());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void readsPastOneHundredReportsAndMasksUnexpectedAnonymousIdentity() throws IOException {
    var requests = new java.util.concurrent.atomic.AtomicInteger();
    HttpServer server = server();
    server.createContext(
        "/rest/v1/community_warning_display",
        exchange -> {
          String query = exchange.getRequestURI().getRawQuery();
          requests.incrementAndGet();
          JSONArray page = new JSONArray();
          if (query.endsWith("offset=0")) {
            for (int index = 0; index < 100; index++) {
              page.put(displayRow(index));
            }
          } else if (query.endsWith("offset=100")) {
            page.put(displayRow(100).put("is_anonymous", true));
          }
          respond(exchange, 200, page.toString());
        });
    server.start();
    try {
      var warnings = dao(server, BOB, "bob-token").findWarningsByMediaId("movie");
      assertEquals(101, warnings.size());
      assertEquals(2, requests.get());
      assertEquals(101, warnings.stream().map(TriggerWarning::getId).distinct().count());
      TriggerWarning anonymous = warnings.get(100);
      assertEquals("Anonymous", anonymous.getAuthorName());
      assertEquals("", anonymous.getAuthorId());
      assertEquals(null, anonymous.getLikesReceived());
      assertEquals(null, anonymous.getMoviesReviewed());
      assertEquals(java.time.Instant.parse("2026-12-04T18:00:00Z"), anonymous.getCreatedAt());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void malformedDateIsReportedAsInvalidCommunityData() throws IOException {
    HttpServer server = server();
    server.createContext(
        "/rest/v1/community_warning_display",
        exchange ->
            respond(
                exchange,
                200,
                new JSONArray().put(displayRow(1).put("created_at", "not-a-date")).toString()));
    server.start();
    try {
      var adapter = dao(server, BOB, "bob-token");
      assertEquals(
          "Supabase returned invalid Community data.",
          assertThrows(IllegalStateException.class, () -> adapter.findWarningsByMediaId("movie"))
              .getMessage());
    } finally {
      server.stop(0);
    }
  }

  private static JSONObject displayRow(int index) {
    return new JSONObject()
        .put("id", "report-" + index)
        .put("media_id", "movie")
        .put("author_id", ALICE.toString())
        .put("community_author_name", "Alice")
        .put("movies_reviewed", 4)
        .put("likes_received", 8)
        .put("description", "Example")
        .put("severity", "LOW")
        .put("created_at", "2026-12-04T18:00:00+00:00")
        .put(
            "community_trigger_categories",
            new JSONObject().put("name", "violence").put("display_name", "Violence"));
  }

  @Test
  void mapsOnlyUniqueCategoryConflictsToAlreadyExists() throws IOException {
    HttpServer server = server();
    server.createContext(
        "/rest/v1/community_trigger_categories",
        exchange -> respond(exchange, 409, "{\"code\":\"23505\"}"));
    server.start();
    try {
      assertFalse(
          dao(server, ALICE, "alice-token")
              .addCategoryIfAbsent(TriggerCategory.community("Flashes", "Flashing lights")));
    } finally {
      server.stop(0);
    }
  }

  @Test
  void deleteRequestUsesActiveSessionAndTreatsRepeatedDeletionAsNoChange() throws IOException {
    var stored = new java.util.concurrent.atomic.AtomicBoolean(true);
    var requestBody = new AtomicReference<JSONObject>();
    HttpServer server = server();
    server.createContext(
        "/rest/v1/rpc/community_delete_own_warning",
        exchange -> {
          requestBody.set(
              new JSONObject(
                  new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
          boolean owner =
              "Bearer alice-token".equals(exchange.getRequestHeaders().getFirst("Authorization"));
          respond(exchange, 200, Boolean.toString(owner && stored.compareAndSet(true, false)));
        });
    server.start();
    try {
      String warningId = "00000000-0000-0000-0000-000000000003";
      var alice = dao(server, ALICE, "alice-token");
      var bob = dao(server, BOB, "bob-token");
      assertFalse(bob.deleteOwnWarning(warningId));
      assertTrue(stored.get());
      assertTrue(alice.deleteOwnWarning(warningId));
      assertFalse(alice.deleteOwnWarning(warningId));
      assertEquals(java.util.Set.of("report_id"), requestBody.get().keySet());
      assertEquals(warningId, requestBody.get().getString("report_id"));
    } finally {
      server.stop(0);
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "{}", "true false"})
  void rejectsMalformedDeleteConfirmation(String response) throws IOException {
    HttpServer server = server();
    server.createContext(
        "/rest/v1/rpc/community_delete_own_warning", exchange -> respond(exchange, 200, response));
    server.start();
    try {
      var store = dao(server, ALICE, "alice-token");
      assertThrows(IllegalStateException.class, () -> store.deleteOwnWarning("report"));
    } finally {
      server.stop(0);
    }
  }

  /** Checks that an empty insert response completes before duplicate IDs are reported. */
  @Test
  void savingAnAlreadyStoredWarningIdIsReportedInsteadOfFailing() throws IOException {
    AtomicReference<Integer> posts = new AtomicReference<>(0);
    CompletableFuture<Void> emptyResponse = new CompletableFuture<>();
    HttpServer server = server();
    server.createContext(
        "/rest/v1/community_trigger_warnings",
        exchange -> {
          posts.set(posts.get() + 1);
          exchange.getRequestBody().readAllBytes();
          if (posts.get() == 1) {
            try {
              respond(exchange, 201, "");
              emptyResponse.complete(null);
            } catch (IOException error) {
              emptyResponse.completeExceptionally(error);
              throw error;
            }
          } else {
            respond(
                exchange,
                409,
                new JSONObject()
                    .put("code", "23505")
                    .put("message", "duplicate key value violates unique constraint")
                    .toString());
          }
        });
    server.start();
    try {
      var alice = dao(server, ALICE, "alice-token");
      var warning =
          new TriggerWarning(
              UUID.randomUUID().toString(),
              "movie-42",
              ALICE.toString(),
              new TriggerCategory("violence", "Violence"),
              10,
              12,
              "Auto-detected",
              SeverityThreshold.MEDIUM);

      assertTrue(alice.saveWarningIfAbsent(warning));
      assertDoesNotThrow(() -> emptyResponse.get(5, TimeUnit.SECONDS));
      assertFalse(alice.saveWarningIfAbsent(warning));
      assertThrows(IllegalStateException.class, () -> alice.saveWarning(warning));
      assertEquals(3, posts.get().intValue());
    } finally {
      server.stop(0);
    }
  }

  private static HttpServer server() throws IOException {
    return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
  }

  private static SupabaseCommunityWarningDataAccessObject dao(
      HttpServer server, UUID user, String token) {
    return new SupabaseCommunityWarningDataAccessObject(
        URI.create("http://127.0.0.1:" + server.getAddress().getPort()), KEY, user, () -> token);
  }

  private static void respond(HttpExchange exchange, int status, String body) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    try {
      exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
      if (bytes.length > 0) {
        exchange.getResponseBody().write(bytes);
      }
    } finally {
      exchange.close();
    }
  }
}
