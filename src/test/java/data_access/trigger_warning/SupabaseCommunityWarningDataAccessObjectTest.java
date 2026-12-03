package data_access.trigger_warning;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        server.createContext("/rest/v1/community_trigger_warnings", exchange -> {
            key.set(exchange.getRequestHeaders().getFirst("apikey"));
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if (exchange.getRequestMethod().equals("POST")) {
                writerAuth.set(auth);
                JSONObject body = new JSONObject(new String(exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8));
                stored.set(body);
                respond(exchange, 201, "");
            } else {
                readerAuth.set(auth);
                String query = exchange.getRequestURI().getRawQuery();
                filter.set(query);
                JSONObject row = new JSONObject(stored.get().toString()).put("author_id", ALICE.toString())
                        .put("community_trigger_categories", new JSONObject().put("name", "violence")
                                .put("display_name", "Violence"));
                respond(exchange, 200, query.endsWith("offset=0") ? "[" + row + "]" : "[]");
            }
        });
        server.start();
        try {
            var alice = dao(server, ALICE, "alice-token");
            var bob = dao(server, BOB, "bob-token");
            var warning = new TriggerWarning(UUID.randomUUID().toString(), "movie / 42", ALICE.toString(),
                    new TriggerCategory("violence", "Violence"), null, null, "Warning description",
                    SeverityThreshold.HIGH);

            assertThrows(IllegalArgumentException.class, () -> bob.saveWarning(warning));
            alice.saveWarning(warning);
            TriggerWarning shared = bob.findWarningsByMediaId(warning.getMediaId()).get(0);

            assertEquals(KEY, key.get());
            assertEquals("Bearer alice-token", writerAuth.get());
            assertEquals("Bearer bob-token", readerAuth.get());
            assertTrue(filter.get().contains("media_id=eq.movie%20%2F%2042"));
            assertFalse(stored.get().has("author_id"));
            assertEquals(warning.getId(), shared.getId());
            assertEquals(warning.getAuthorId(), shared.getAuthorId());
            assertEquals(SeverityThreshold.HIGH, shared.getSeverity());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void mapsOnlyUniqueCategoryConflictsToAlreadyExists() throws IOException {
        HttpServer server = server();
        server.createContext("/rest/v1/community_trigger_categories",
                exchange -> respond(exchange, 409, "{\"code\":\"23505\"}"));
        server.start();
        try {
            assertFalse(dao(server, ALICE, "alice-token")
                    .addCategoryIfAbsent(TriggerCategory.community("Flashes", "Flashing lights")));
        } finally {
            server.stop(0);
        }
    }

    private static HttpServer server() throws IOException {
        return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    private static SupabaseCommunityWarningDataAccessObject dao(HttpServer server, UUID user, String token) {
        return new SupabaseCommunityWarningDataAccessObject(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort()), KEY, user, () -> token);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        try {
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
        } finally {
            exchange.close();
        }
    }
}
