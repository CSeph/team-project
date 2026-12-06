package data_access.trigger_warning;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.TriggerCategoryCatalog;
import entity.WarningComment;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.comment_on_warning.CommentOnWarningDataAccessInterface;
import use_case.community.CommunityWarningQueries;
import use_case.create_category.CreateCategoryDataAccessInterface;
import use_case.submit_warning.SubmitWarningDataAccessInterface;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Stores community reports using one authenticated Supabase account.
 *
 * <ul>
 *   <li>Input: existing community use cases supply categories, warnings, and comments.</li>
 *   <li>Action: sends authenticated requests through the existing community storage ports.</li>
 *   <li>Output: confirmed writes or readable records return to those use cases.</li>
 * </ul>
 *
 * <p>SOLID: DIP implements application-owned interfaces. Pattern: Repository Adapter.</p>
 */
public final class SupabaseCommunityWarningDataAccessObject implements SubmitWarningDataAccessInterface,
        CreateCategoryDataAccessInterface, CommentOnWarningDataAccessInterface, CommunityWarningQueries {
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
     *   <li>Input: composition supplies the project, public key, owner UUID, and token source.</li>
     *   <li>Action: validates the destination and retains the authenticated owner's identity.</li>
     *   <li>Output: existing warning forms receive the community storage interfaces.</li>
     * </ul>
     *
     * <p>SOLID: ISP receives only the needed authentication fields. Pattern: Adapter.</p>
     *
     * @param projectUrl project HTTPS origin, or loopback HTTP for isolated tests
     * @param publishableKey public Supabase client key
     * @param userId captured Auth UUID used for author validation
     * @param accessToken token supplier which rejects a different current account
     */
    public SupabaseCommunityWarningDataAccessObject(URI projectUrl, String publishableKey,
                                                   UUID userId, Supplier<String> accessToken) {
        String host = projectUrl.getHost();
        boolean local = "localhost".equals(host) || "127.0.0.1".equals(host);
        if (host == null || projectUrl.getUserInfo() != null
                || projectUrl.getQuery() != null || projectUrl.getFragment() != null
                || (projectUrl.getPath() != null && !projectUrl.getPath().isEmpty()
                && !"/".equals(projectUrl.getPath()))
                || !("https".equals(projectUrl.getScheme()) || (local && "http".equals(projectUrl.getScheme())))) {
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
                final List<TriggerCategory> databaseCategories = read(
                        CATEGORIES,
                        "select=name,display_name,description&order=name",
                        this::category);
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
        return listCategories().stream().filter(category -> category.getName().equalsIgnoreCase(name.strip()))
                .findFirst();
    }

    @Override
    public boolean addCategoryIfAbsent(TriggerCategory category) {
        JSONObject body = new JSONObject().put("name", category.getName())
                .put("display_name", category.getDisplayName()).put("description", category.getDescription());
        return insert(CATEGORIES, body, "23505");
    }

    @Override
    public void saveWarning(TriggerWarning warning) {
        requireAuthor(warning.getAuthorId());
        JSONObject body = new JSONObject().put("id", warning.getId()).put("media_id", warning.getMediaId())
                .put("category_name", warning.getCategory().getName()).put("description", warning.getDescription())
                .put("severity", warning.getSeverity().name()).put("start_seconds", warning.getStartSeconds())
                .put("end_seconds", warning.getEndSeconds());
        insert(WARNINGS, body, null);
    }

    @Override
    public List<TriggerWarning> findWarningsByMediaId(String mediaId) {
        String query = "select=id,media_id,author_id,description,severity,start_seconds,end_seconds,"
                + CATEGORIES + "(name,display_name,description)&order=created_at,id&media_id=" + equalTo(mediaId);
        return read(WARNINGS, query, row -> new TriggerWarning(row.getString("id"), row.getString("media_id"),
                row.getString("author_id"), category(row.getJSONObject(CATEGORIES)),
                seconds(row, "start_seconds"), seconds(row, "end_seconds"), row.getString("description"),
                SeverityThreshold.valueOf(row.getString("severity"))));
    }

    @Override
    public boolean addCommentIfWarningExists(WarningComment comment) {
        requireAuthor(comment.getAuthorId());
        return insert(COMMENTS, new JSONObject().put("warning_id", comment.getWarningId())
                .put("text", comment.getText()), "23503");
    }

    @Override
    public List<WarningComment> findCommentsByWarningId(String warningId) {
        return read(COMMENTS, "select=warning_id,author_id,text&order=created_at,id&warning_id=" + equalTo(warningId),
                row -> new WarningComment(row.getString("warning_id"), row.getString("author_id"),
                        row.getString("text")));
    }

    private TriggerCategory category(JSONObject row) {
        return new TriggerCategory(
                row.getString("name"),
                row.getString("display_name"),
                row.isNull("description") ? null : row.getString("description"));
    }

    private static Integer seconds(JSONObject row, String key) {
        return row.isNull(key) ? null : row.getInt(key);
    }

    private static String equalTo(String value) {
        return "eq." + URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private void requireAuthor(String authorId) {
        if (!userId.equals(authorId)) {
            throw new IllegalArgumentException("The author must match the signed-in Supabase user.");
        }
    }

    private <T> List<T> read(String table, String query, Function<JSONObject, T> decode) {
        List<T> result = new ArrayList<>();
        while (true) {
            HttpResponse<String> response = send(request(table + "?" + query + "&limit=" + PAGE_SIZE
                    + "&offset=" + result.size()).GET().build());
            if (response.statusCode() != 200) {
                throw failure(response);
            }
            final JSONArray page;
            try {
                page = new JSONArray(response.body());
                for (int index = 0; index < page.length(); index++) {
                    result.add(decode.apply(page.getJSONObject(index)));
                }
            } catch (JSONException | IllegalArgumentException error) {
                throw new IllegalStateException("Supabase returned invalid report data.", error);
            }
            if (page.length() < PAGE_SIZE) {
                return List.copyOf(result);
            }
        }
    }

    private boolean insert(String table, JSONObject body, String conflictCode) {
        HttpResponse<String> response = send(request(table).header("Content-Type", "application/json")
                .header("Prefer", "return=minimal,missing=default")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build());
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
            throw new IllegalStateException("Sign in to Supabase to access trigger reports.");
        }
        if (token.chars().anyMatch(value -> value <= 32 || value > 126)) {
            throw new IllegalStateException(
                    "The report account session is invalid. Sign in again.");
        }
        return HttpRequest.newBuilder(endpoint.resolve(resource)).timeout(TIMEOUT)
                .header("apikey", publishableKey).header("Authorization", "Bearer " + token);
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

    private static IllegalStateException failure(HttpResponse<String> response) {
        return new IllegalStateException("Supabase report request failed (HTTP " + response.statusCode() + ").");
    }
}
