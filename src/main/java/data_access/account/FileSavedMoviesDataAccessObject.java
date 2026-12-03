package data_access.account;

import entity.account.User;
import entity.movie.Movie;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.json.JSONArray;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/**
 * Stores account-isolated movie snapshots in a separate local CSV table.
 *
 * <ul>
 *   <li>Input: application ports supply account names and immutable selected-movie metadata.
 *   <li>Action: stores account-isolated movie snapshots in a separate local CSV table.
 *   <li>Output: validated snapshots return to saved-movie business rules after successful writes.
 * </ul>
 *
 * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
 * Adapter.
 */
public class FileSavedMoviesDataAccessObject implements SavedMoviesDataAccessInterface {
  private static final List<String> HEADER =
      List.of(
          "username",
          "movie_id",
          "title",
          "release_year",
          "poster_url",
          "genres",
          "vote_average",
          "overview");

  private final Path savedMoviesPath;
  private final LoginUserDataAccessInterface accounts;
  private final Map<String, Map<String, Movie>> savedMovies = new LinkedHashMap<>();
  private final Map<User, String> observedOwners = new IdentityHashMap<>();

  /**
   * Opens saved metadata and removes collections whose accounts no longer exist.
   *
   * <ul>
   *   <li>Input: composition supplies a separate CSV path and the existing login port.
   *   <li>Action: validates the whole table before atomically removing orphan movie rows.
   *   <li>Output: existing accounts retain their movies; reused names cannot reclaim purged rows.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * <p>Storage failure: an IOException while opening or cleaning the CSV becomes
   * IllegalStateException. Invalid input is never rewritten, and account files are never changed.
   *
   * @param csvPath separate saved-movie table location supplied by composition
   * @param accounts existing application login provider
   */
  public FileSavedMoviesDataAccessObject(Path csvPath, LoginUserDataAccessInterface accounts) {
    savedMoviesPath = Objects.requireNonNull(csvPath).toAbsolutePath().normalize();
    this.accounts = Objects.requireNonNull(accounts);
    try {
      for (List<String> record : CsvFile.read(savedMoviesPath, HEADER)) {
        final String username = record.get(0);
        if (username.isBlank()) {
          throw new IllegalArgumentException("A saved movie account name is required.");
        }
        final Movie movie = readMovie(record);
        final Map<String, Movie> collection =
            savedMovies.computeIfAbsent(username, name -> new LinkedHashMap<>());
        if (collection.putIfAbsent(movie.getId(), movie) != null) {
          throw new IllegalArgumentException("A saved movie is duplicated for this account.");
        }
      }
      for (String username : savedMovies.keySet()) {
        final User account = accounts.get(username);
        if (account != null) {
          observedOwners.put(account, username);
        }
      }
      reconcileAccounts();
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException("Cannot open local saved movie storage.", exception);
    }
  }

  /**
   * Reads the shared account session without owning another login flow.
   *
   * <ul>
   *   <li>Input: the saved-movies interactor requests the active username.
   *   <li>Action: reads the shared account session without performing storage IO.
   *   <li>Output: the existing login port supplies its current session identity.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @return the existing login port supplies its current session identity
   */
  public String getCurrentUsername() {
    return accounts.getCurrentUsername();
  }

  /**
   * Reads immutable snapshots and reconciles a live account rename.
   *
   * <ul>
   *   <li>Input: the interactor or profile adapter supplies an existing username.
   *   <li>Action: reads immutable snapshots and reconciles a live account rename.
   *   <li>Output: that account collection returns after any required owner migration.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param username existing account name supplied by the application boundary
   * @return that account collection returns after any required owner migration
   */
  public synchronized List<Movie> getSavedMovies(String username) {
    requireAccount(username);
    return List.copyOf(savedMovies.getOrDefault(username, Map.of()).values());
  }

  /**
   * Atomically stores one loaded movie snapshot for an existing account.
   *
   * <ul>
   *   <li>Input: the interactor supplies the username and selected Movie entity.
   *   <li>Action: atomically stores one loaded movie snapshot for an existing account.
   *   <li>Output: disk and memory publish the same replacement collection.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param username existing account name supplied by the application boundary
   * @param movie already-loaded movie supplied by the input boundary
   */
  public synchronized void saveMovie(String username, Movie movie) {
    final Movie snapshot = copyMovie(movie);
    requireAccount(username);
    final Map<String, Map<String, Movie>> replacement = copyCollections();
    replacement
        .computeIfAbsent(username, name -> new LinkedHashMap<>())
        .put(snapshot.getId(), snapshot);
    commit(replacement);
  }

  /**
   * Atomically removes an existing saved movie when present.
   *
   * <ul>
   *   <li>Input: the interactor supplies an account name and provider ID.
   *   <li>Action: atomically removes an existing saved movie when present.
   *   <li>Output: a successful write publishes the collection without that ID.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param username existing account name supplied by the application boundary
   * @param movieId provider identity selected by the view
   */
  public synchronized void removeMovie(String username, String movieId) {
    if (movieId == null || movieId.isBlank()) {
      throw new IllegalArgumentException("A movie identifier is required.");
    }
    requireAccount(username);
    if (!savedMovies.getOrDefault(username, Map.of()).containsKey(movieId)) {
      return;
    }
    final Map<String, Map<String, Movie>> replacement = copyCollections();
    replacement.get(username).remove(movieId);
    commit(replacement);
  }

  /**
   * Returns the actual saved-movie storage location.
   *
   * <ul>
   *   <li>Input: a test or diagnostic caller requests the configured path.
   *   <li>Action: returns the actual saved-movie storage location.
   *   <li>Output: the immutable normalized path identifies the separate movie table.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @return the immutable normalized path identifies the separate movie table
   */
  public Path getSavedMoviesPath() {
    return savedMoviesPath;
  }

  /**
   * Validates ownership and follows a live account rename.
   *
   * <ul>
   *   <li>Input: a storage operation supplies a username from the authoritative session.
   *   <li>Action: validates ownership and follows a live account rename.
   *   <li>Output: valid accounts are remembered and renamed movie rows are committed first.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param username existing account name supplied by the application boundary
   */
  private void requireAccount(String username) {
    reconcileAccounts();
    final User account = username == null || username.isBlank() ? null : accounts.get(username);
    if (account == null) {
      throw new IllegalArgumentException("The saved movie account does not exist.");
    }
    observedOwners.put(account, username);
  }

  /**
   * Reconciles all known live renames before removing collections for missing accounts.
   *
   * <ul>
   *   <li>Input: the login port supplies current accounts and previously observed user objects.
   *   <li>Action: follows verified renames, drops orphan rows, and atomically writes any change.
   *   <li>Output: saved operations see only current owners after cleanup succeeds.
   * </ul>
   *
   * <p>SOLID: SRP keeps movie ownership cleanup in its storage adapter. Pattern: Adapter. Password
   * changes may replace a User object, so identity changes alone do not delete a collection.
   * Without a stable account ID, an unobserved deletion and same-name recreation cannot be
   * distinguished. Write failures propagate before the collection or observed-owner indexes are
   * published.
   */
  private void reconcileAccounts() {
    final Map<String, String> renames = new LinkedHashMap<>();
    observedOwners.forEach(
        (owner, previous) -> {
          final String current = owner.getName();
          if (!previous.equals(current) && accounts.get(current) == owner) {
            renames.put(previous, current);
          }
        });
    final Set<String> renamedDestinations = new HashSet<>(renames.values());
    final Map<String, Map<String, Movie>> replacement = new LinkedHashMap<>();
    savedMovies.forEach(
        (username, movies) -> {
          if (renames.containsKey(username)
              || (accounts.get(username) != null && !renamedDestinations.contains(username))) {
            replacement
                .computeIfAbsent(
                    renames.getOrDefault(username, username), name -> new LinkedHashMap<>())
                .putAll(movies);
          }
        });
    if (!replacement.equals(savedMovies)) {
      commit(replacement);
    }
    observedOwners.clear();
    savedMovies
        .keySet()
        .forEach(
            username -> {
              final User account = accounts.get(username);
              if (account != null) {
                observedOwners.put(account, username);
              }
            });
  }

  /**
   * Copies collection indexes before attempting a mutation.
   *
   * <ul>
   *   <li>Input: a persistence operation requests the current memory state.
   *   <li>Action: copies collection indexes before attempting a mutation.
   *   <li>Output: independent maps are returned for transactional replacement.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @return independent maps are returned for transactional replacement
   */
  private Map<String, Map<String, Movie>> copyCollections() {
    final Map<String, Map<String, Movie>> replacement = new LinkedHashMap<>();
    savedMovies.forEach(
        (username, movies) -> replacement.put(username, new LinkedHashMap<>(movies)));
    return replacement;
  }

  /**
   * Publishes memory only after atomic CSV replacement succeeds.
   *
   * <ul>
   *   <li>Input: a mutation supplies the complete replacement collection indexes.
   *   <li>Action: publishes memory only after atomic CSV replacement succeeds.
   *   <li>Output: the CSV file and memory expose the same committed movie metadata.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * <p>Storage failure: IOException is translated to IllegalStateException for the use-case failure
   * boundary. Memory is published only after the atomic file replacement succeeds.
   *
   * @param replacement independent replacement indexes for all accounts
   */
  private void commit(Map<String, Map<String, Movie>> replacement) {
    final List<List<String>> records = new ArrayList<>();
    replacement.forEach(
        (username, movies) -> {
          for (Movie movie : movies.values()) {
            records.add(
                List.of(
                    username,
                    movie.getId(),
                    movie.getTitle(),
                    String.valueOf(movie.getReleaseYear()),
                    emptyIfNull(movie.getPosterUrl()),
                    new JSONArray(movie.getGenres()).toString(),
                    Double.isNaN(movie.getVoteAverage())
                        ? ""
                        : String.valueOf(movie.getVoteAverage()),
                    emptyIfNull(movie.getOverview())));
          }
        });
    try {
      CsvFile.write(savedMoviesPath, HEADER, records);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot save the local movie collection.", exception);
    }
    savedMovies.clear();
    savedMovies.putAll(replacement);
  }

  /**
   * Decodes one validated-width CSV record into a movie snapshot.
   *
   * <ul>
   *   <li>Input: the CSV reader supplies the native text columns.
   *   <li>Action: decodes one validated-width CSV record into a movie snapshot.
   *   <li>Output: an immutable metadata-only Movie is returned to the collection loader.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param record text fields supplied by the loader or writer
   * @return an immutable metadata-only Movie is returned to the collection loader
   */
  private static Movie readMovie(List<String> record) {
    final JSONArray genres = new JSONArray(record.get(5));
    final List<String> names = new ArrayList<>();
    for (int index = 0; index < genres.length(); index++) {
      names.add(genres.getString(index));
    }
    return copyMovie(
        new Movie(
            record.get(1),
            record.get(2),
            Integer.parseInt(record.get(3)),
            record.get(4),
            names,
            record.get(6).isEmpty() ? Double.NaN : Double.parseDouble(record.get(6)),
            record.get(7)));
  }

  /**
   * Copies supported movie metadata without retaining UI or API dependencies.
   *
   * <ul>
   *   <li>Input: a save or CSV load supplies a Movie entity.
   *   <li>Action: copies supported movie metadata without retaining UI or API dependencies.
   *   <li>Output: a validated independent metadata snapshot is stored in the collection.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param movie already-loaded movie supplied by the input boundary
   * @return a validated independent metadata snapshot is stored in the collection
   */
  private static Movie copyMovie(Movie movie) {
    if (movie == null) {
      throw new IllegalArgumentException("A movie is required.");
    }
    if (movie.getReleaseYear() < 0
        || (!Double.isNaN(movie.getVoteAverage())
            && (!Double.isFinite(movie.getVoteAverage())
                || movie.getVoteAverage() < 0
                || movie.getVoteAverage() > 10))) {
      throw new IllegalArgumentException("The saved movie year or rating is invalid.");
    }
    return new Movie(
        movie.getId(),
        movie.getTitle(),
        movie.getReleaseYear(),
        emptyIfNull(movie.getPosterUrl()),
        movie.getGenres(),
        movie.getVoteAverage(),
        emptyIfNull(movie.getOverview()));
  }

  /**
   * Normalizes absent optional text before CSV encoding.
   *
   * <ul>
   *   <li>Input: metadata copying supplies a nullable poster or description value.
   *   <li>Action: normalizes absent optional text before CSV encoding.
   *   <li>Output: a non-null string returns to the saved snapshot or writer.
   * </ul>
   *
   * <p>SOLID: DIP implements the saved-movie port and reuses the existing login port. Pattern:
   * Adapter.
   *
   * @param value optional text supplied by metadata copying
   * @return a non-null string returns to the saved snapshot or writer
   */
  private static String emptyIfNull(String value) {
    return value == null ? "" : value;
  }
}
