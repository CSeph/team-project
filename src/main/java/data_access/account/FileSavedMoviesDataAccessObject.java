package data_access.account;

import entity.movie.Movie;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.json.JSONArray;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/**
 * Per-account saved movie snapshots in a local CSV table. Mutations atomically replace the table
 * before publishing memory changes; share one instance for each storage location within the JVM.
 * Rows for accounts absent from the account table are retained without granting access to them.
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

  /** Opens a saved movie table and reuses the application's existing login session. */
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
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException("Cannot open local saved movie storage.", exception);
    }
  }

  @Override
  public String getCurrentUsername() {
    return accounts.getCurrentUsername();
  }

  @Override
  public synchronized List<Movie> getSavedMovies(String username) {
    requireAccount(username);
    return List.copyOf(savedMovies.getOrDefault(username, Map.of()).values());
  }

  @Override
  public synchronized void saveMovie(String username, Movie movie) {
    requireAccount(username);
    final Movie snapshot = copyMovie(movie);
    final Map<String, Map<String, Movie>> replacement = copyCollections();
    replacement
        .computeIfAbsent(username, name -> new LinkedHashMap<>())
        .put(snapshot.getId(), snapshot);
    commit(replacement);
  }

  @Override
  public synchronized void removeMovie(String username, String movieId) {
    requireAccount(username);
    if (movieId == null || movieId.isBlank()) {
      throw new IllegalArgumentException("A movie identifier is required.");
    }
    if (!savedMovies.getOrDefault(username, Map.of()).containsKey(movieId)) {
      return;
    }
    final Map<String, Map<String, Movie>> replacement = copyCollections();
    replacement.get(username).remove(movieId);
    commit(replacement);
  }

  /** Returns the actual saved movie table location for diagnostics and demos. */
  public Path getSavedMoviesPath() {
    return savedMoviesPath;
  }

  private void requireAccount(String username) {
    if (username == null || username.isBlank() || accounts.get(username) == null) {
      throw new IllegalArgumentException("The saved movie account does not exist.");
    }
  }

  private Map<String, Map<String, Movie>> copyCollections() {
    final Map<String, Map<String, Movie>> replacement = new LinkedHashMap<>();
    savedMovies.forEach(
        (username, movies) -> replacement.put(username, new LinkedHashMap<>(movies)));
    return replacement;
  }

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

  private static String emptyIfNull(String value) {
    return value == null ? "" : value;
  }
}
