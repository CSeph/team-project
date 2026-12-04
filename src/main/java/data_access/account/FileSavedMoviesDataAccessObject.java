package data_access.account;

import data_access.supabase.SupabaseAuthDataAccessObject;
import data_access.supabase.SupabaseSession;

import entity.movie.Movie;

import org.json.JSONArray;

import use_case.saved_movies.SavedMoviesDataAccessInterface;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stores account-isolated movie snapshots in a separate local CSV file.
 *
 * The username comes from the authenticated Supabase session.
 * This class does not authenticate users or check the old CSV account file.
 */
public class FileSavedMoviesDataAccessObject
        implements SavedMoviesDataAccessInterface {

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

  private final SupabaseAuthDataAccessObject accounts;

  private final Map<String, Map<String, Movie>> savedMovies =
          new LinkedHashMap<>();

  /**
   * Loads saved movies from the configured CSV file.
   *
   * @param csvPath location of the saved movies CSV file
   * @param accounts shared Supabase authentication DAO
   */
  public FileSavedMoviesDataAccessObject(
          Path csvPath,
          SupabaseAuthDataAccessObject accounts) {

    savedMoviesPath =
            Objects.requireNonNull(csvPath)
                    .toAbsolutePath()
                    .normalize();

    this.accounts = Objects.requireNonNull(accounts);

    try {
      for (List<String> record :
              CsvFile.read(savedMoviesPath, HEADER)) {

        final String username = record.get(0);

        if (username.isBlank()) {
          throw new IllegalArgumentException(
                  "A saved movie account name is required.");
        }

        final Movie movie = readMovie(record);

        final Map<String, Movie> collection =
                savedMovies.computeIfAbsent(
                        username,
                        name -> new LinkedHashMap<>());

        if (collection.putIfAbsent(
                movie.getId(), movie) != null) {

          throw new IllegalArgumentException(
                  "A saved movie is duplicated for this account.");
        }
      }
    }
    catch (IOException | RuntimeException exception) {
      throw new IllegalStateException(
              "Cannot open local saved movie storage.",
              exception);
    }
  }

  /**
   * Returns the username of the currently authenticated user.
   *
   * @return current username, or null if nobody is logged in
   */
  @Override
  public String getCurrentUsername() {

    final SupabaseSession session =
            accounts.getCurrentSession();

    if (session == null) {
      return null;
    }

    return session.getUsername();
  }

  /**
   * Returns the saved movies belonging to a username.
   *
   * @param username authenticated username
   * @return saved movies for that username
   */
  @Override
  public synchronized List<Movie> getSavedMovies(String username) {

    requireUsername(username);

    return List.copyOf(
            savedMovies.getOrDefault(
                    username, Map.of()).values());
  }

  /**
   * Saves a movie for a username.
   *
   * @param username authenticated username
   * @param movie movie to save
   */
  @Override
  public synchronized void saveMovie(
          String username, Movie movie) {

    requireUsername(username);

    final Movie snapshot = copyMovie(movie);

    final Map<String, Map<String, Movie>> replacement =
            copyCollections();

    replacement
            .computeIfAbsent(
                    username,
                    name -> new LinkedHashMap<>())
            .put(snapshot.getId(), snapshot);

    commit(replacement);
  }

  /**
   * Removes a saved movie if it exists.
   *
   * @param username authenticated username
   * @param movieId movie identifier
   */
  @Override
  public synchronized void removeMovie(
          String username, String movieId) {

    requireUsername(username);

    if (movieId == null || movieId.isBlank()) {
      throw new IllegalArgumentException(
              "A movie identifier is required.");
    }

    if (!savedMovies
            .getOrDefault(username, Map.of())
            .containsKey(movieId)) {
      return;
    }

    final Map<String, Map<String, Movie>> replacement =
            copyCollections();

    replacement.get(username).remove(movieId);

    commit(replacement);
  }

  /**
   * Returns the configured CSV file location.
   *
   * @return saved movies CSV path
   */
  public Path getSavedMoviesPath() {
    return savedMoviesPath;
  }

  /**
   * Validates the username supplied by the application session.
   *
   * @param username authenticated username
   */
  private static void requireUsername(String username) {

    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException(
              "A saved movie username is required.");
    }
  }

  /**
   * Copies the current saved movie collections.
   *
   * @return independent replacement maps
   */
  private Map<String, Map<String, Movie>> copyCollections() {

    final Map<String, Map<String, Movie>> replacement =
            new LinkedHashMap<>();

    savedMovies.forEach(
            (username, movies) ->
                    replacement.put(
                            username,
                            new LinkedHashMap<>(movies)));

    return replacement;
  }

  /**
   * Writes the replacement collections before updating memory.
   *
   * @param replacement replacement movie collections
   */
  private void commit(
          Map<String, Map<String, Movie>> replacement) {

    final List<List<String>> records = new ArrayList<>();

    replacement.forEach(
            (username, movies) -> {
              for (Movie movie : movies.values()) {

                records.add(
                        List.of(
                                username,
                                movie.getId(),
                                movie.getTitle(),
                                String.valueOf(
                                        movie.getReleaseYear()),
                                emptyIfNull(movie.getPosterUrl()),
                                new JSONArray(
                                        movie.getGenres()).toString(),
                                Double.isNaN(
                                        movie.getVoteAverage())
                                        ? ""
                                        : String.valueOf(
                                        movie.getVoteAverage()),
                                emptyIfNull(movie.getOverview())));
              }
            });

    try {
      CsvFile.write(savedMoviesPath, HEADER, records);
    }
    catch (IOException exception) {
      throw new IllegalStateException(
              "Cannot save the local movie collection.",
              exception);
    }

    savedMovies.clear();
    savedMovies.putAll(replacement);
  }

  /**
   * Reads one movie from a CSV record.
   *
   * @param record CSV fields
   * @return decoded movie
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
                    record.get(6).isEmpty()
                            ? Double.NaN
                            : Double.parseDouble(record.get(6)),
                    record.get(7)));
  }

  /**
   * Creates a validated independent movie snapshot.
   *
   * @param movie movie to copy
   * @return copied movie
   */
  private static Movie copyMovie(Movie movie) {

    if (movie == null) {
      throw new IllegalArgumentException(
              "A movie is required.");
    }

    if (movie.getReleaseYear() < 0
            || (!Double.isNaN(movie.getVoteAverage())
            && (!Double.isFinite(movie.getVoteAverage())
            || movie.getVoteAverage() < 0
            || movie.getVoteAverage() > 10))) {

      throw new IllegalArgumentException(
              "The saved movie year or rating is invalid.");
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
   * Replaces null optional text with an empty string.
   *
   * @param value optional text
   * @return non-null text
   */
  private static String emptyIfNull(String value) {
    return value == null ? "" : value;
  }
}