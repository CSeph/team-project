package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.account.User;
import entity.account.UserFactory;
import entity.movie.Movie;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FileSavedMoviesDataAccessObjectTest {
  private static final String HEADER =
      "username,movie_id,title,release_year,poster_url,genres,vote_average,overview\r\n";
  @TempDir Path directory;
  private FileUserDataAccessObject accounts;

  @BeforeEach
  void prepareAccounts() {
    accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    accounts.save(new User("Toby", "password"));
    accounts.save(new User("Sarina", "other password"));
  }

  /**
   * Checks behavior with existing accounts but no saved-movie CSV.
   *
   * <ul>
   *   <li>Input: existing accounts but no saved-movie CSV.
   *   <li>Action: read both collections, remove an absent movie, and change the shared session.
   *   <li>Output: empty collections do not create a file and session reads follow the account
   *       provider.
   * </ul>
   */
  @Test
  void missingCollectionStartsEmptyWithoutCreatingStorage() {
    final FileSavedMoviesDataAccessObject data = store();
    assertEquals(directory.resolve("saved_movies.csv"), data.getSavedMoviesPath());
    assertFalse(Files.exists(data.getSavedMoviesPath()));
    assertTrue(data.getSavedMovies("Toby").isEmpty());
    assertTrue(data.getSavedMovies("Sarina").isEmpty());
    data.removeMovie("Toby", "42");
    assertFalse(Files.exists(data.getSavedMoviesPath()));
    assertNull(data.getCurrentUsername());
    accounts.setCurrentUsername("Toby");
    assertEquals("Toby", data.getCurrentUsername());
    accounts.setCurrentUsername(null);
    assertNull(data.getCurrentUsername());
  }

  /**
   * Checks behavior with two accounts saving some of the same movie IDs.
   *
   * <ul>
   *   <li>Input: two accounts saving some of the same movie IDs.
   *   <li>Action: save, replace, remove repeatedly, and reopen their collections.
   *   <li>Output: IDs are unique per account, removals are idempotent, and other users retain their
   *       movies.
   * </ul>
   */
  @Test
  void saveReplaceRemoveAndReopenKeepPerAccountCollectionsSeparate() {
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", movie("42", "Minions"));
    data.saveMovie("Toby", movie("43", "Other"));
    data.saveMovie("Toby", movie("42", "Updated Minions"));
    data.saveMovie("Sarina", movie("42", "Sarina's Minions"));
    assertEquals(2, data.getSavedMovies("Toby").size());
    assertEquals("Updated Minions", store().getSavedMovies("Toby").get(0).getTitle());
    data.removeMovie("Toby", "42");
    data.removeMovie("Toby", "42");
    assertEquals("43", store().getSavedMovies("Toby").get(0).getId());
    assertEquals("Sarina's Minions", store().getSavedMovies("Sarina").get(0).getTitle());
    data.removeMovie("Toby", "43");
    assertTrue(store().getSavedMovies("Toby").isEmpty());
    data.removeMovie("Sarina", "42");
    assertEquals(HEADER, read(data.getSavedMoviesPath()));
  }

  /**
   * Checks behavior with a valid CSV row whose account is currently absent.
   *
   * <ul>
   *   <li>Input: a valid CSV row whose account is currently absent.
   *   <li>Action: open storage and attempt missing-account reads and mutations.
   *   <li>Output: startup succeeds while access is rejected and the orphan row is left unchanged.
   * </ul>
   */
  @Test
  void missingAccountsDoNotPreventLoadingOrPermitAccessToTheirSavedMovies() throws Exception {
    final Path file = directory.resolve("saved_movies.csv");
    final String original = HEADER + "Missing,42,Minions,2015,,[],8,Description\r\n";
    Files.writeString(file, original);

    final FileSavedMoviesDataAccessObject data = store();
    assertTrue(data.getSavedMovies("Toby").isEmpty());
    assertTrue(data.getSavedMovies("Sarina").isEmpty());
    assertThrows(IllegalArgumentException.class, () -> data.getSavedMovies("Missing"));
    assertThrows(
        IllegalArgumentException.class, () -> data.saveMovie("Missing", movie("43", "Other")));
    assertThrows(IllegalArgumentException.class, () -> data.removeMovie("Missing", "42"));
    assertNull(accounts.get("Missing"));
    assertEquals(original, Files.readString(file));
  }

  /**
   * Checks behavior with an orphan saved row alongside another existing account.
   *
   * <ul>
   *   <li>Input: an orphan saved row alongside another existing account.
   *   <li>Action: edit the existing account's collection, reload, and restore the absent account.
   *   <li>Output: the orphan metadata survives unrelated edits and remains available to the
   *       restored account.
   * </ul>
   */
  @Test
  void existingAccountEditsRetainMissingAccountsMoviesAcrossReloads() throws Exception {
    final Path file = directory.resolve("saved_movies.csv");
    Files.writeString(file, HEADER + "Missing,42,Minions,2015,,[],8,Description\r\n");

    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", movie("43", "Other"));
    final FileSavedMoviesDataAccessObject reopened = store();
    assertEquals("43", reopened.getSavedMovies("Toby").get(0).getId());
    reopened.removeMovie("Toby", "43");
    final FileSavedMoviesDataAccessObject afterRemoval = store();
    assertTrue(afterRemoval.getSavedMovies("Toby").isEmpty());
    assertThrows(IllegalArgumentException.class, () -> afterRemoval.getSavedMovies("Missing"));

    accounts.save(new User("Missing", "restored password"));
    final Movie restored = afterRemoval.getSavedMovies("Missing").get(0);
    assertEquals("42", restored.getId());
    assertEquals("Minions", restored.getTitle());
    assertEquals(8, restored.getVoteAverage());
    assertEquals("Description", restored.getOverview());
    assertEquals("42", store().getSavedMovies("Missing").get(0).getId());
    assertTrue(store().getSavedMovies("Toby").isEmpty());
  }

  /**
   * Checks behavior with a saved collection cached before the real account-settings rename.
   *
   * <ul>
   *   <li>Input: a saved collection cached before the real account-settings rename.
   *   <li>Action: rename that same account, access its new collection, and reopen both tables.
   *   <li>Output: the saved movie follows the renamed owner and remains separate from the other
   *       account.
   * </ul>
   */
  @Test
  void usernameEditingMovesTheExistingAccountsSavedMoviesOnNextAccess() throws Exception {
    store().saveMovie("Toby", movie("42", "Minions"));
    final FileSavedMoviesDataAccessObject data = store();
    accounts.setCurrentUsername("Toby");
    accounts.saveAccountSettings(
        "Toby", "Renamed", "new password", null, accounts.getTriggerProfile("Toby"));

    assertEquals("Renamed", data.getCurrentUsername());
    assertEquals("42", data.getSavedMovies("Renamed").get(0).getId());
    assertThrows(IllegalArgumentException.class, () -> data.getSavedMovies("Toby"));
    assertTrue(data.getSavedMovies("Sarina").isEmpty());

    final FileUserDataAccessObject reopenedAccounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    final FileSavedMoviesDataAccessObject reopened =
        new FileSavedMoviesDataAccessObject(
            directory.resolve("saved_movies.csv"), reopenedAccounts);
    assertEquals("42", reopened.getSavedMovies("Renamed").get(0).getId());
    assertNull(reopenedAccounts.get("Toby"));
  }

  /**
   * Checks behavior with a renamed account whose movie CSV has been replaced by a directory.
   *
   * <ul>
   *   <li>Input: a renamed account whose movie CSV has been replaced by a directory.
   *   <li>Action: attempt owner migration, restore the file, and retry.
   *   <li>Output: the failed write loses no movies and the subsequent migration persists
   *       successfully.
   * </ul>
   */
  @Test
  void failedOwnerRenameRetainsTheCollectionAndCanBeRetried() throws Exception {
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", movie("42", "Minions"));
    final Path file = data.getSavedMoviesPath();
    final String original = read(file);
    accounts.saveAccountSettings("Toby", "Renamed", null, null, accounts.getTriggerProfile("Toby"));

    Files.delete(file);
    Files.createDirectory(file);
    assertThrows(IllegalStateException.class, () -> data.getSavedMovies("Renamed"));
    Files.delete(file);
    Files.writeString(file, original);

    assertEquals("42", data.getSavedMovies("Renamed").get(0).getId());
    assertEquals("42", store().getSavedMovies("Renamed").get(0).getId());
    assertTrue(data.getSavedMovies("Sarina").isEmpty());
  }

  /**
   * Checks behavior with movie fields and an in-memory account name containing quotes, commas,
   * Unicode, and line breaks.
   *
   * <ul>
   *   <li>Input: movie fields and an in-memory account name containing quotes, commas, Unicode, and
   *       line breaks.
   *   <li>Action: save the movie and reopen only its saved-movie table.
   *   <li>Output: all metadata is preserved through quoted UTF-8 CSV encoding.
   * </ul>
   */
  @Test
  void quotesCommasUnicodeAndNewlinesInMovieFieldsAndUsernamesRoundTrip() {
    final String username = "To,by\n名字 \"A\"";
    accounts.save(new User(username, "password"));
    final Movie original =
        new Movie(
            "id,\"42\"\n",
            "Minions, \"映画\"\r\nTwo",
            2015,
            "https://example.invalid/a,b?x=\"c\"",
            List.of("Animation, Family", "日本語\nComedy"),
            7.25,
            "Quoted \"description\"\r\nSecond line, and more.");
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie(username, original);
    final Movie reopened = store().getSavedMovies(username).get(0);
    assertEquals(original.getId(), reopened.getId());
    assertEquals(original.getTitle(), reopened.getTitle());
    assertEquals(original.getReleaseYear(), reopened.getReleaseYear());
    assertEquals(original.getPosterUrl(), reopened.getPosterUrl());
    assertEquals(original.getGenres(), reopened.getGenres());
    assertEquals(original.getVoteAverage(), reopened.getVoteAverage());
    assertEquals(original.getOverview(), reopened.getOverview());
    assertTrue(read(data.getSavedMoviesPath()).contains("\"\"映画\"\""));
  }

  /**
   * Checks behavior with a movie without poster, genres, overview, known year, or rating.
   *
   * <ul>
   *   <li>Input: a movie without poster, genres, overview, known year, or rating.
   *   <li>Action: save, reopen, and attempt to mutate the returned list.
   *   <li>Output: unknown values remain honest placeholders and collection snapshots are immutable.
   * </ul>
   */
  @Test
  void absentOptionalMetadataAndUnknownYearAndRatingRoundTrip() {
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", new Movie("42", "Minions", 0, null, null, Double.NaN, null));
    final Movie movie = store().getSavedMovies("Toby").get(0);
    assertEquals(0, movie.getReleaseYear());
    assertEquals("", movie.getPosterUrl());
    assertEquals("", movie.getOverview());
    assertTrue(movie.getGenres().isEmpty());
    assertTrue(Double.isNaN(movie.getVoteAverage()));
    assertThrows(UnsupportedOperationException.class, () -> data.getSavedMovies("Toby").clear());
  }

  /**
   * Checks behavior with an existing saved movie plus invalid users, IDs, null movies, years, and
   * ratings.
   *
   * <ul>
   *   <li>Input: an existing saved movie plus invalid users, IDs, null movies, years, and ratings.
   *   <li>Action: attempt each invalid storage operation.
   *   <li>Output: validation rejects the requests without changing committed bytes or the current
   *       collection.
   * </ul>
   */
  @Test
  void invalidMutationsLeaveStoredCollectionUnchanged() {
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", movie("42", "Minions"));
    final String before = read(data.getSavedMoviesPath());
    for (String invalid : new String[] {null, "", "  ", "Missing"}) {
      assertThrows(IllegalArgumentException.class, () -> data.getSavedMovies(invalid));
      assertThrows(IllegalArgumentException.class, () -> data.saveMovie(invalid, movie("43", "X")));
      assertThrows(IllegalArgumentException.class, () -> data.removeMovie(invalid, "42"));
    }
    for (String invalid : new String[] {null, "", "  "}) {
      assertThrows(IllegalArgumentException.class, () -> data.removeMovie("Toby", invalid));
    }
    assertThrows(IllegalArgumentException.class, () -> data.saveMovie("Toby", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> data.saveMovie("Toby", new Movie("43", "X", -1, null, null, 0, null)));
    for (double invalid : new double[] {-0.1, 10.1, Double.POSITIVE_INFINITY}) {
      assertThrows(
          IllegalArgumentException.class,
          () -> data.saveMovie("Toby", new Movie("43", "X", 0, null, null, invalid, null)));
    }
    assertEquals(before, read(data.getSavedMoviesPath()));
    assertEquals("42", data.getSavedMovies("Toby").get(0).getId());
  }

  /**
   * Checks behavior with an existing collection with an oversized replacement or directory blocking
   * the file.
   *
   * <ul>
   *   <li>Input: an existing collection with an oversized replacement or directory blocking the
   *       file.
   *   <li>Action: attempt the unsupported write and removal.
   *   <li>Output: IO-related failures preserve committed data and memory without leaving temporary
   *       files.
   * </ul>
   */
  @Test
  void failedWritesLeaveDiskAndMemoryIntactAndRemoveTemporaryFiles() throws Exception {
    final FileSavedMoviesDataAccessObject data = store();
    data.saveMovie("Toby", movie("42", "Minions"));
    final String before = read(data.getSavedMoviesPath());
    assertThrows(
        IllegalStateException.class,
        () -> data.saveMovie("Toby", movie("43", "x".repeat(8_000_001))));
    assertEquals(before, read(data.getSavedMoviesPath()));
    assertEquals(1, data.getSavedMovies("Toby").size());
    try (Stream<Path> paths = Files.list(directory)) {
      assertFalse(paths.anyMatch(path -> path.toString().endsWith(".tmp")));
    }
    Files.delete(data.getSavedMoviesPath());
    Files.createDirectory(data.getSavedMoviesPath());
    assertThrows(IllegalStateException.class, () -> data.removeMovie("Toby", "42"));
    assertEquals(1, data.getSavedMovies("Toby").size());
  }

  /**
   * Checks behavior with sixteen distinct movies submitted through one shared store.
   *
   * <ul>
   *   <li>Input: sixteen distinct movies submitted through one shared store.
   *   <li>Action: run concurrent save tasks and reopen the CSV.
   *   <li>Output: all sixteen movies survive both in memory and on disk.
   * </ul>
   */
  @Test
  void concurrentSavesThroughOneSharedInstanceDoNotLoseMovies() throws Exception {
    final FileSavedMoviesDataAccessObject data = store();
    final ExecutorService workers = Executors.newFixedThreadPool(4);
    try {
      final List<Future<?>> tasks = new java.util.ArrayList<>();
      for (int index = 0; index < 16; index++) {
        final String id = String.valueOf(index);
        tasks.add(workers.submit(() -> data.saveMovie("Toby", movie(id, "Movie " + id))));
      }
      for (Future<?> task : tasks) {
        task.get();
      }
    } finally {
      workers.shutdownNow();
    }
    assertEquals(16, data.getSavedMovies("Toby").size());
    assertEquals(16, store().getSavedMovies("Toby").size());
  }

  /**
   * Checks behavior with malformed headers, missing identities, invalid metadata, or duplicate CSV
   * rows.
   *
   * <ul>
   *   <li>Input: malformed headers, missing identities, invalid metadata, or duplicate CSV rows.
   *   <li>Action: open each damaged saved-movie table.
   *   <li>Output: validation fails without overwriting the original file.
   * </ul>
   *
   * @param malformed malformed CSV content supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "wrong,header\n",
        ",42,Minions,2015,,[],8,Description\n",
        "  ,42,Minions,2015,,[],8,Description\n",
        "Toby,,Minions,2015,,[],8,Description\n",
        "Toby,42, ,2015,,[],8,Description\n",
        "Toby,42,Minions,invalid,,[],8,Description\n",
        "Toby,42,Minions,-1,,[],8,Description\n",
        "Toby,42,Minions,2015,,{},8,Description\n",
        "Toby,42,Minions,2015,,[3],8,Description\n",
        "Toby,42,Minions,2015,,[],oops,Description\n",
        "Toby,42,Minions,2015,,[],11,Description\n",
        "Toby,42,Minions,2015,,[],Infinity,Description\n",
        "Toby,42,Minions,2015,,[],8\n",
        "Toby,42,Minions,2015,,[],8,Description\n" + "Toby,42,Minions,2015,,[],8,Description\n"
      })
  void malformedCollectionsFailWithoutOverwriting(String malformed) throws Exception {
    final String text =
        malformed.isEmpty() || malformed.startsWith("wrong") ? malformed : HEADER + malformed;
    final Path file = directory.resolve("saved_movies.csv");
    Files.writeString(file, text);
    assertThrows(IllegalStateException.class, this::store);
    assertEquals(text, Files.readString(file));
  }

  /**
   * Checks behavior with a saved-movie path occupied by a directory or symbolic link.
   *
   * <ul>
   *   <li>Input: a saved-movie path occupied by a directory or symbolic link.
   *   <li>Action: attempt to open either unsupported storage location.
   *   <li>Output: the store rejects it and leaves the linked target unchanged.
   * </ul>
   */
  @Test
  void rejectsDirectoryOrSymbolicLinkWithoutChangingItsTarget() throws Exception {
    final Path file = directory.resolve("saved_movies.csv");
    Files.createDirectory(file);
    assertThrows(IllegalStateException.class, this::store);
    Files.delete(file);
    final Path target = directory.resolve("actual.csv");
    Files.writeString(target, HEADER);
    Files.createSymbolicLink(file, target);
    assertThrows(IllegalStateException.class, this::store);
    assertEquals(HEADER, Files.readString(target));
  }

  private FileSavedMoviesDataAccessObject store() {
    return new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts);
  }

  private static Movie movie(String id, String title) {
    return new Movie(id, title, 2015, "", List.of("Animation"), Double.NaN, "Description");
  }

  private static String read(Path path) {
    try {
      return Files.readString(path);
    } catch (java.io.IOException exception) {
      throw new AssertionError(exception);
    }
  }
}
