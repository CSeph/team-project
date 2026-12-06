package data_access.account;

import data_access.movie.MovieJsonMapper;
import data_access.supabase.SupabaseHttpClient;
import entity.movie.Movie;
import interface_adapter.movie_api.MovieSessionSource;
import interface_adapter.movie_api.MovieSessionSource.Session;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/**
 * Prepares authenticated saved-movie persistence for the team's future Supabase login.
 *
 * <ul>
 *   <li>Input: existing saved-movie use cases supply usernames, identities, and loaded movies.
 *   <li>Action: validates one supplied session and accesses only its UUID-owned backend rows.
 *   <li>Output: immutable metadata snapshots return through the existing persistence interface.
 * </ul>
 *
 * <p>SOLID: DIP implements the application-owned persistence port without replacing account
 * authentication. Pattern: Adapter and Repository. Supabase row-level security remains the
 * authoritative owner check; the adapter additionally rejects mismatched session context.
 */
public final class SupabaseSavedMoviesDataAccessObject implements SavedMoviesDataAccessInterface {
  private static final String TABLE = "rest/v1/movie_saved_items";
  private static final int MAX_SAVED_MOVIES = 500;
  private static final UUID EMPTY_ID = new UUID(0, 0);
  private static final String SESSION_REQUIRED =
      "A matching, active Supabase session is required to access saved movies.";
  private final SupabaseHttpClient http;
  private final Supplier<String> currentUsername;
  private final MovieSessionSource sessions;
  private final Clock clock;

  /**
   * Connects authenticated persistence without changing local login or account storage.
   *
   * <ul>
   *   <li>Input: composition supplies the HTTP client, existing account name, and future login
   *       port.
   *   <li>Action: retains those boundaries with the system clock for token expiration checks.
   *   <li>Output: saved-movie use cases receive an optional backend persistence adapter.
   * </ul>
   *
   * @param http shared Supabase transport supplied by composition
   * @param currentUsername current local application account supplier
   * @param sessions authentication snapshots supplied by the future login implementation
   */
  public SupabaseSavedMoviesDataAccessObject(
      SupabaseHttpClient http, Supplier<String> currentUsername, MovieSessionSource sessions) {
    this(http, currentUsername, sessions, Clock.systemUTC());
  }

  /**
   * Supplies an explicit clock for deterministic token-expiration verification.
   *
   * <ul>
   *   <li>Input: composition or tests supply the persistence boundaries and a clock.
   *   <li>Action: retains dependencies without authenticating or creating backend accounts.
   *   <li>Output: operations can validate session lifetime against the supplied clock.
   * </ul>
   *
   * @param http shared Supabase transport
   * @param currentUsername existing application account supplier
   * @param sessions future authentication snapshot source
   * @param clock clock used to reject expired access tokens
   */
  public SupabaseSavedMoviesDataAccessObject(
      SupabaseHttpClient http,
      Supplier<String> currentUsername,
      MovieSessionSource sessions,
      Clock clock) {
    this.http = Objects.requireNonNull(http);
    this.currentUsername = Objects.requireNonNull(currentUsername);
    this.sessions = Objects.requireNonNull(sessions);
    this.clock = Objects.requireNonNull(clock);
  }

  /**
   * Reports the existing application account without synthesizing a Supabase login.
   *
   * <ul>
   *   <li>Input: the saved-movie controller or interactor requests current account context.
   *   <li>Action: delegates to the supplied local account source.
   *   <li>Output: the existing username or null returns without sending HTTP traffic.
   * </ul>
   *
   * @return current application username, or null when logged out
   */
  @Override
  public String getCurrentUsername() {
    return currentUsername.get();
  }

  /**
   * Reads bounded, account-owned saved metadata without fetching full reports again.
   *
   * <ul>
   *   <li>Input: a saved-movie use case supplies the account captured when its action began.
   *   <li>Action: validates one session, filters by its UUID, and validates every returned row.
   *   <li>Output: an immutable collection reaches the use case, or a controlled storage failure.
   * </ul>
   *
   * @param username account captured by the calling use case
   * @return immutable, metadata-only saved movie snapshots
   */
  @Override
  public List<Movie> getSavedMovies(String username) {
    final Session session = requireSession(username);
    final String path =
        TABLE
            + "?select=user_id,movie_id,metadata,vote_average&user_id=eq."
            + session.getUserId()
            + "&order=saved_at.asc,movie_id.asc&limit="
            + (MAX_SAVED_MOVIES + 1);
    final HttpResponse<String> response = request("GET", path, session, null, null);
    requireStatus(response, 200);
    try {
      final JSONArray rows = new JSONArray(response.body());
      if (rows.length() > MAX_SAVED_MOVIES) {
        throw new IllegalArgumentException("The collection is too large.");
      }
      final List<Movie> movies = new ArrayList<>();
      final Set<String> identities = new HashSet<>();
      for (int index = 0; index < rows.length(); index++) {
        final JSONObject row = rows.getJSONObject(index);
        if (!session.getUserId().toString().equals(row.getString("user_id"))) {
          throw new IllegalArgumentException("The saved row has a different owner.");
        }
        final String id = positiveId(row.get("movie_id"));
        final JSONObject metadata = row.getJSONObject("metadata");
        if (!id.equals(positiveId(metadata.get("id"))) || !identities.add(id)) {
          throw new IllegalArgumentException("The saved movie identity is inconsistent.");
        }
        // Legacy Movie snapshots use string IDs; the shared provider mapper expects a number.
        metadata.put("id", Long.parseLong(id));
        final Object year = metadata.opt("releaseYear");
        if (year != null && year != JSONObject.NULL) {
          if (!(year instanceof Number) || new BigDecimal(year.toString()).intValueExact() < 0) {
            throw new IllegalArgumentException("The saved release year is invalid.");
          }
        }
        final Movie movie = MovieJsonMapper.fromSearchApi(metadata);
        movies.add(
            snapshot(
                new Movie(
                    id,
                    movie.getTitle(),
                    movie.getReleaseYear(),
                    movie.getPosterUrl(),
                    movie.getGenres(),
                    score(row.opt("vote_average")),
                    movie.getOverview())));
      }
      return List.copyOf(movies);
    } catch (JSONException | IllegalArgumentException | ArithmeticException exception) {
      throw new IllegalStateException("Supabase returned invalid saved movie data.");
    }
  }

  /**
   * Saves a minimal metadata snapshot using only the originally captured authenticated owner.
   *
   * <ul>
   *   <li>Input: the use case supplies its captured username and already-loaded movie.
   *   <li>Action: validates a session and upserts native metadata under that session's UUID.
   *   <li>Output: a successful response confirms persistence without a second provider API call.
   * </ul>
   *
   * @param username account captured when Save was requested
   * @param movie selected immutable movie metadata
   */
  @Override
  public void saveMovie(String username, Movie movie) {
    final Session session = requireSession(username);
    final Movie value = snapshot(movie);
    final JSONObject row =
        new JSONObject()
            .put("user_id", session.getUserId().toString())
            .put("movie_id", Long.parseLong(value.getId()))
            .put("metadata", new JSONObject(value.getApiData()))
            .put(
                "vote_average",
                Double.isNaN(value.getVoteAverage()) ? JSONObject.NULL : value.getVoteAverage());
    requireStatus(
        request(
            "POST",
            TABLE + "?on_conflict=user_id,movie_id",
            session,
            row.toString(),
            "resolution=merge-duplicates,return=minimal"),
        200,
        201,
        204);
  }

  /**
   * Removes one identity using both authenticated owner and movie filters.
   *
   * <ul>
   *   <li>Input: the use case supplies the account captured at Remove and its movie identity.
   *   <li>Action: validates the session and sends an idempotent owner-filtered deletion.
   *   <li>Output: successful removal returns without affecting another owner's matching movie.
   * </ul>
   *
   * @param username account captured when Remove was requested
   * @param movieId positive provider movie identity
   */
  @Override
  public void removeMovie(String username, String movieId) {
    final Session session = requireSession(username);
    final String id = positiveId(movieId);
    requireStatus(
        request(
            "DELETE",
            TABLE + "?user_id=eq." + session.getUserId() + "&movie_id=eq." + id,
            session,
            null,
            "return=minimal"),
        200,
        204);
  }

  /**
   * Captures a single authenticated snapshot without reassigning work to a later account.
   *
   * <ul>
   *   <li>Input: a data operation supplies the username captured by its caller.
   *   <li>Action: compares the local account and validates the supplied UUID, token, and expiry.
   *   <li>Output: that immutable session alone supplies ownership and authorization for the call.
   * </ul>
   *
   * @param username account captured by the calling operation
   * @return matching unexpired authenticated session
   */
  private Session requireSession(String username) {
    if (username == null || username.isBlank() || !username.equals(currentUsername.get())) {
      throw new IllegalStateException(SESSION_REQUIRED);
    }
    final Session session = sessions.currentSession();
    if (session == null
        || !username.equals(session.getUsername())
        || session.getUserId() == null
        || EMPTY_ID.equals(session.getUserId())
        || session.getAccessToken() == null
        || session.getAccessToken().isBlank()
        || session.getAccessToken().chars().anyMatch(value -> value <= 32 || value >= 127)
        || session.getExpiresAt() == null
        || !session.getExpiresAt().isAfter(clock.instant())) {
      throw new IllegalStateException(SESSION_REQUIRED);
    }
    return session;
  }

  /**
   * Translates transport failures without changing credentials or retrying another account.
   *
   * <ul>
   *   <li>Input: an operation supplies a path, body, and its already captured session.
   *   <li>Action: sends authenticated HTTP; restores interruption and translates IOExceptions.
   *   <li>Output: the caller receives a bounded response or a controlled persistence failure.
   * </ul>
   *
   * @param method HTTP operation
   * @param path project-relative REST path
   * @param session captured authenticated owner
   * @param body serialized row, or null for a bodyless operation
   * @param prefer PostgREST preference, or null
   * @return HTTP response returned by the shared transport
   */
  private HttpResponse<String> request(
      String method, String path, Session session, String body, String prefer) {
    try {
      return http.request(method, path, session.getAccessToken(), body, prefer);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("The Supabase saved movie operation was interrupted.");
    } catch (IOException exception) {
      throw new IllegalStateException("Supabase saved movie storage could not be reached.");
    }
  }

  /**
   * Accepts only the documented successful statuses for the requested REST operation.
   *
   * <ul>
   *   <li>Input: the HTTP operation supplies its response and permitted status codes.
   *   <li>Action: rejects failures without exposing a provider response body or bearer token.
   *   <li>Output: the operation can publish success only after a confirmed successful status.
   * </ul>
   *
   * @param response bounded transport response
   * @param allowed successful statuses for the operation
   */
  private static void requireStatus(HttpResponse<String> response, int... allowed) {
    for (int value : allowed) {
      if (response.statusCode() == value) {
        return;
      }
    }
    throw new IllegalStateException(
        "Supabase saved movie storage rejected the request (HTTP " + response.statusCode() + ").");
  }

  /**
   * Copies only the seven saved-movie fields, omitting reports and arbitrary provider objects.
   *
   * <ul>
   *   <li>Input: a save or validated REST row supplies a Movie entity.
   *   <li>Action: validates its identity, year, and score and constructs a metadata-only copy.
   *   <li>Output: the REST row or application receives the same compact snapshot shape as CSV.
   * </ul>
   *
   * @param movie loaded movie supplied by the caller
   * @return immutable basic metadata snapshot
   */
  private static Movie snapshot(Movie movie) {
    if (movie == null) {
      throw new IllegalArgumentException("Select a movie before saving it.");
    }
    final String id = positiveId(movie.getId());
    final double rating = movie.getVoteAverage();
    if (movie.getReleaseYear() < 0
        || !Double.isNaN(rating) && (!Double.isFinite(rating) || rating < 0 || rating > 10)) {
      throw new IllegalArgumentException("The saved movie metadata is invalid.");
    }
    return new Movie(
        id,
        movie.getTitle(),
        movie.getReleaseYear(),
        movie.getPosterUrl(),
        movie.getGenres(),
        rating,
        movie.getOverview());
  }

  /**
   * Normalizes an exact positive provider identity within PostgreSQL bigint range.
   *
   * <ul>
   *   <li>Input: a caller or REST row supplies its movie identity.
   *   <li>Action: rejects absent, fractional, nonnumeric, and overflowing identities.
   *   <li>Output: a canonical numeric string is safe for REST filters and metadata comparison.
   * </ul>
   *
   * @param value provider identity represented as a string or JSON number
   * @return canonical positive decimal identity
   */
  private static String positiveId(Object value) {
    try {
      final long id;
      if (value instanceof Number) {
        id = new BigDecimal(value.toString()).longValueExact();
      } else if (value instanceof String && ((String) value).matches("[1-9][0-9]{0,18}")) {
        id = Long.parseLong((String) value);
      } else {
        throw new IllegalArgumentException("Select a valid movie identity.");
      }
      if (id <= 0) {
        throw new IllegalArgumentException("Select a valid movie identity.");
      }
      return Long.toString(id);
    } catch (ArithmeticException | NumberFormatException exception) {
      throw new IllegalArgumentException("Select a valid movie identity.");
    }
  }

  /**
   * Decodes the nullable stored score without inventing a provider rating.
   *
   * <ul>
   *   <li>Input: a REST row supplies a numeric vote_average or JSON null.
   *   <li>Action: validates finite scores in the existing zero-to-ten range.
   *   <li>Output: the metadata snapshot receives the number or NaN for an unknown score.
   * </ul>
   *
   * @param value nullable numeric score from the saved row
   * @return score or NaN when unknown
   */
  private static double score(Object value) {
    if (value == null || value == JSONObject.NULL) {
      return Double.NaN;
    }
    if (!(value instanceof Number)) {
      throw new IllegalArgumentException("The stored score is invalid.");
    }
    final double rating = ((Number) value).doubleValue();
    if (!Double.isFinite(rating) || rating < 0 || rating > 10) {
      throw new IllegalArgumentException("The stored score is invalid.");
    }
    return rating;
  }
}
