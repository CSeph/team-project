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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.account.login.LoginUserDataAccessInterface;

/** Tests account resets against temporary CSV files and observable runtime account changes. */
class SavedMoviesAccountResetIntegrationTest {
  private static final String ACCOUNT_HEADER = "username,password,profilePicturePath\n";
  private static final String MOVIE_HEADER =
      "username,movie_id,title,release_year,poster_url,genres,vote_average,overview\r\n";
  @TempDir Path directory;
  private FileUserDataAccessObject accounts;

  @BeforeEach
  void createAccounts() {
    accounts = fileAccounts();
    accounts.save(new User("Alice", "alice-test-password"));
    accounts.save(new User("Bob", "bob-test-password"));
  }

  /**
   * Scenario: restarting without deleting accounts retains both owners' saved movies.
   *
   * <ul>
   *   <li>Input: two existing CSV accounts with distinct saved movies.
   *   <li>Action: reopen the account and movie stores and read both collections.
   *   <li>Output: both movies survive and the movie CSV bytes are unchanged.
   * </ul>
   */
  @Test
  void unchangedAccountsKeepTheirSavedMoviesAcrossProgramRestarts() throws Exception {
    final FileSavedMoviesDataAccessObject original = store(accounts);
    original.saveMovie("Alice", movie("41"));
    original.saveMovie("Bob", movie("42"));
    final String before = Files.readString(moviePath());

    final FileSavedMoviesDataAccessObject reopened = store(fileAccounts());

    assertEquals("41", reopened.getSavedMovies("Alice").get(0).getId());
    assertEquals("42", reopened.getSavedMovies("Bob").get(0).getId());
    assertEquals(before, Files.readString(moviePath()));
  }

  /**
   * Scenario: resetting every CSV account before restart must not let reused names inherit movies.
   *
   * <ul>
   *   <li>Input: Alice and Bob have saved movies, then users.csv is reset to its header.
   *   <li>Action: reopen storage before registering new accounts with the same usernames.
   *   <li>Output: orphan rows are removed from disk and both new accounts start empty after reload.
   * </ul>
   */
  @Test
  void resettingAllAccountsBeforeRestartPurgesMoviesBeforeUsernamesAreReused() throws Exception {
    final FileSavedMoviesDataAccessObject original = store(accounts);
    original.saveMovie("Alice", movie("41"));
    original.saveMovie("Bob", movie("42"));
    Files.writeString(accountPath(), ACCOUNT_HEADER);

    final FileUserDataAccessObject resetAccounts = fileAccounts();
    final FileSavedMoviesDataAccessObject afterReset = store(resetAccounts);
    assertEquals(MOVIE_HEADER, Files.readString(moviePath()));
    assertEquals(ACCOUNT_HEADER, Files.readString(accountPath()));

    resetAccounts.save(new User("Alice", "new-alice-test-password"));
    resetAccounts.save(new User("Bob", "new-bob-test-password"));
    assertTrue(afterReset.getSavedMovies("Alice").isEmpty());
    assertTrue(afterReset.getSavedMovies("Bob").isEmpty());
    final FileSavedMoviesDataAccessObject reopened = store(fileAccounts());
    assertTrue(reopened.getSavedMovies("Alice").isEmpty());
    assertTrue(reopened.getSavedMovies("Bob").isEmpty());
  }

  /**
   * Scenario: deleting one CSV account must preserve another account's collection.
   *
   * <ul>
   *   <li>Input: Alice and Bob have saved movies, and only Bob remains in users.csv.
   *   <li>Action: reopen both stores, then register a new Alice account.
   *   <li>Output: Bob keeps his movie and the new Alice cannot reclaim the removed row.
   * </ul>
   */
  @Test
  void deletingOneAccountPurgesOnlyItsMoviesAndPreservesOtherOwners() throws Exception {
    final FileSavedMoviesDataAccessObject original = store(accounts);
    original.saveMovie("Alice", movie("41"));
    original.saveMovie("Bob", movie("42"));
    Files.writeString(accountPath(), ACCOUNT_HEADER + "Bob,bob-test-password,\n");

    final FileUserDataAccessObject remaining = fileAccounts();
    final FileSavedMoviesDataAccessObject reopened = store(remaining);
    assertEquals("42", reopened.getSavedMovies("Bob").get(0).getId());
    assertFalse(Files.readString(moviePath()).contains("Alice"));
    remaining.save(new User("Alice", "replacement-test-password"));
    assertTrue(reopened.getSavedMovies("Alice").isEmpty());
    assertEquals("42", store(fileAccounts()).getSavedMovies("Bob").get(0).getId());
  }

  /**
   * Scenario: runtime deletion is reconciled before another account reads its collection.
   *
   * <ul>
   *   <li>Input: a mutable login port with saved movies for Alice and Bob.
   *   <li>Action: remove Alice, read Bob, and recreate Alice under the same name.
   *   <li>Output: Bob retains his movie; Alice's orphan is removed from disk and cannot reappear.
   * </ul>
   */
  @Test
  void readingAnotherAccountAfterRuntimeDeletionPurgesTheDeletedOwnersMovies() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Bob", movie("42"));

    runtime.users.remove("Alice");
    assertEquals("42", data.getSavedMovies("Bob").get(0).getId());
    assertFalse(Files.readString(moviePath()).contains("Alice"));
    runtime.save(new User("Alice", "replacement-test-password"));
    assertTrue(data.getSavedMovies("Alice").isEmpty());
    assertTrue(store(runtime).getSavedMovies("Alice").isEmpty());
  }

  /**
   * Scenario: access by a deleted account cleans its rows before returning the missing-account
   * error.
   *
   * <ul>
   *   <li>Input: Alice's cached movie collection and a login port which no longer contains Alice.
   *   <li>Action: request Alice's collection, then register a replacement account with that name.
   *   <li>Output: the missing account is rejected and the replacement receives an empty collection.
   * </ul>
   */
  @Test
  void missingAccountAccessPurgesItsRowsBeforeRejectingTheRequest() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    runtime.users.remove("Alice");

    assertThrows(IllegalArgumentException.class, () -> data.getSavedMovies("Alice"));
    assertEquals(MOVIE_HEADER, Files.readString(moviePath()));
    runtime.save(new User("Alice", "replacement-test-password"));
    assertTrue(data.getSavedMovies("Alice").isEmpty());
  }

  /**
   * Scenario: session reads stay free of storage IO while collection access reconciles a reset.
   *
   * <ul>
   *   <li>Input: Alice's saved movie and a mutable account port whose accounts are cleared.
   *   <li>Action: read the current session, then request Alice's collection before recreating
   *       Alice.
   *   <li>Output: the identity read leaves disk untouched, then collection access purges the
   *       orphan.
   * </ul>
   */
  @Test
  void sessionReadStaysPureAndCollectionAccessReconcilesAnObservedRuntimeReset() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    final String original = Files.readString(moviePath());
    runtime.users.clear();

    assertNull(data.getCurrentUsername());
    assertEquals(original, Files.readString(moviePath()));
    assertThrows(IllegalArgumentException.class, () -> data.getSavedMovies("Alice"));
    assertEquals(MOVIE_HEADER, Files.readString(moviePath()));
    runtime.save(new User("Alice", "replacement-test-password"));
    assertTrue(data.getSavedMovies("Alice").isEmpty());
  }

  /**
   * Scenario: a verified rename must be applied before another account triggers orphan cleanup.
   *
   * <ul>
   *   <li>Input: Alice's and Bob's saved movies and Alice's unchanged account object.
   *   <li>Action: rename Alice to Renamed, then read Bob before reading Renamed.
   *   <li>Output: Alice's movie follows Renamed and Bob's collection remains unchanged.
   * </ul>
   */
  @Test
  void readingAnotherOwnerFirstPreservesTheRenamedAccountsMovies() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Bob", movie("42"));
    runtime.rename("Alice", "Renamed");

    assertEquals("42", data.getSavedMovies("Bob").get(0).getId());
    assertEquals("41", data.getSavedMovies("Renamed").get(0).getId());
    assertEquals("41", store(runtime).getSavedMovies("Renamed").get(0).getId());
    assertFalse(Files.readString(moviePath()).contains("Alice"));
  }

  /**
   * Scenario: saving for another account first must reconcile both a rename and a deletion.
   *
   * <ul>
   *   <li>Input: Alice and Carol have saved movies; Bob is another existing account.
   *   <li>Action: rename Alice, delete Carol, and save Bob's movie before any collection read.
   *   <li>Output: Renamed keeps Alice's movie, Bob receives his movie, and Carol's rows are purged.
   * </ul>
   */
  @Test
  void savingAnotherOwnersMovieFirstReconcilesRenamedAndDeletedAccounts() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    runtime.save(new User("Carol", "carol-test-password"));
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Carol", movie("43"));
    runtime.rename("Alice", "Renamed");
    runtime.users.remove("Carol");

    data.saveMovie("Bob", movie("42"));

    assertEquals("41", data.getSavedMovies("Renamed").get(0).getId());
    assertEquals("42", data.getSavedMovies("Bob").get(0).getId());
    assertFalse(Files.readString(moviePath()).contains("Carol"));
    runtime.save(new User("Carol", "replacement-test-password"));
    assertTrue(store(runtime).getSavedMovies("Carol").isEmpty());
  }

  /**
   * Scenario: renaming into a deleted account's old name must not merge that account's movies.
   *
   * <ul>
   *   <li>Input: Alice and Bob have distinct saved movies and observed account objects.
   *   <li>Action: delete Bob and rename Alice to Bob before the next saved-movie access.
   *   <li>Output: the renamed Alice retains only her own movie, including after CSV reload.
   * </ul>
   */
  @Test
  void renamingIntoDeletedUsernameCannotInheritThatAccountsMovies() {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Bob", movie("42"));
    runtime.users.remove("Bob");
    runtime.rename("Alice", "Bob");

    assertEquals(1, data.getSavedMovies("Bob").size());
    assertEquals("41", data.getSavedMovies("Bob").get(0).getId());
    assertEquals(1, store(runtime).getSavedMovies("Bob").size());
  }

  /**
   * Scenario: reusing an old username after a live rename must not claim the renamed owner's
   * movies.
   *
   * <ul>
   *   <li>Input: Alice's saved movie and an observed account object renamed to Renamed.
   *   <li>Action: register a new Alice before the next movie operation and read that new account.
   *   <li>Output: new Alice starts empty while Renamed retains the original movie after reload.
   * </ul>
   */
  @Test
  void reusingOldUsernameBeforeRenameReconciliationCannotClaimTheOriginalMovies() {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    runtime.rename("Alice", "Renamed");
    runtime.save(new User("Alice", "replacement-test-password"));

    assertTrue(data.getSavedMovies("Alice").isEmpty());
    assertEquals("41", data.getSavedMovies("Renamed").get(0).getId());
    assertEquals("41", store(runtime).getSavedMovies("Renamed").get(0).getId());
  }

  /**
   * Scenario: multiple observed account renames must not merge their original collections.
   *
   * <ul>
   *   <li>Input: distinct Alice and Bob account objects with distinct saved movies.
   *   <li>Action: swap their usernames through an unused temporary name before any movie read.
   *   <li>Output: each original account retains only its own movie under its final name.
   * </ul>
   */
  @Test
  void multiplePendingRenamesPreserveEachOriginalCollectionWithoutMerging() {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Bob", movie("42"));
    runtime.rename("Alice", "Temporary");
    runtime.rename("Bob", "Alice");
    runtime.rename("Temporary", "Bob");

    assertEquals(
        List.of("42"),
        data.getSavedMovies("Alice").stream()
            .map(Movie::getId)
            .collect(java.util.stream.Collectors.toList()));
    assertEquals(
        List.of("41"),
        data.getSavedMovies("Bob").stream()
            .map(Movie::getId)
            .collect(java.util.stream.Collectors.toList()));
  }

  /**
   * Scenario: the existing password use case replaces User objects without deleting their accounts.
   *
   * <ul>
   *   <li>Input: Alice's saved movie and the existing file-backed account store.
   *   <li>Action: change Alice's password through its account port and reopen both CSV stores.
   *   <li>Output: Alice's movie survives the replacement object and remains present after restart.
   * </ul>
   */
  @Test
  void passwordReplacementPreservesTheSameAccountsCollectionAcrossRestart() {
    final FileSavedMoviesDataAccessObject data = store(accounts);
    data.saveMovie("Alice", movie("41"));
    accounts.changePassword(new User("Alice", "updated-test-password"));

    assertEquals("41", data.getSavedMovies("Alice").get(0).getId());
    assertEquals("41", store(fileAccounts()).getSavedMovies("Alice").get(0).getId());
  }

  /**
   * Scenario: an IOException during runtime cleanup must fail closed and allow an atomic retry.
   *
   * <ul>
   *   <li>Input: Alice and Bob's movies, Alice deleted, and a directory blocking the CSV path.
   *   <li>Action: attempt cleanup, restore the original CSV, then retry before recreating Alice.
   *   <li>Output: failure does not publish a partial collection; retry preserves Bob and purges
   *       Alice.
   * </ul>
   */
  @Test
  void failedCleanupRejectsAccessAndCanRetryWithoutLosingAnotherOwnersMovies() throws Exception {
    final MutableAccounts runtime = new MutableAccounts();
    final FileSavedMoviesDataAccessObject data = store(runtime);
    data.saveMovie("Alice", movie("41"));
    data.saveMovie("Bob", movie("42"));
    final String original = Files.readString(moviePath());
    runtime.users.remove("Alice");
    Files.delete(moviePath());
    Files.createDirectory(moviePath());

    assertNull(data.getCurrentUsername());
    assertThrows(IllegalStateException.class, () -> data.getSavedMovies("Bob"));
    Files.delete(moviePath());
    Files.writeString(moviePath(), original);

    assertEquals("42", data.getSavedMovies("Bob").get(0).getId());
    assertFalse(Files.readString(moviePath()).contains("Alice"));
    runtime.save(new User("Alice", "replacement-test-password"));
    assertTrue(data.getSavedMovies("Alice").isEmpty());
  }

  /**
   * Scenario: a malformed active-owner row must block startup cleanup of otherwise valid orphan
   * rows.
   *
   * <ul>
   *   <li>Input: a valid orphan row followed by a malformed movie belonging to Alice.
   *   <li>Action: construct the saved-movie adapter.
   *   <li>Output: validation fails before cleanup can rewrite any original CSV bytes.
   * </ul>
   */
  @Test
  void invalidInputIsFullyRejectedBeforeAnyOrphanCleanupWrites() throws Exception {
    final String invalid =
        MOVIE_HEADER
            + "Missing,41,Old movie,2015,,[],8,Description\r\n"
            + "Alice,42,Current movie,invalid,,[],8,Description\r\n";
    Files.writeString(moviePath(), invalid);

    assertThrows(IllegalStateException.class, () -> store(accounts));
    assertEquals(invalid, Files.readString(moviePath()));
  }

  /**
   * Scenario: an empty account store without a movie CSV requires no replacement file.
   *
   * <ul>
   *   <li>Input: an empty login port and an absent saved-movie file.
   *   <li>Action: open the adapter and read the current session.
   *   <li>Output: the empty store stays empty without creating a CSV.
   * </ul>
   */
  @Test
  void emptyResetStoreDoesNotCreateAnUnnecessaryMovieFile() {
    final MutableAccounts runtime = new MutableAccounts();
    runtime.users.clear();

    store(runtime).getCurrentUsername();

    assertFalse(Files.exists(moviePath()));
  }

  private FileUserDataAccessObject fileAccounts() {
    return new FileUserDataAccessObject(accountPath().toString(), new UserFactory());
  }

  private FileSavedMoviesDataAccessObject store(LoginUserDataAccessInterface ownerSource) {
    return new FileSavedMoviesDataAccessObject(moviePath(), ownerSource);
  }

  private Path accountPath() {
    return directory.resolve("users.csv");
  }

  private Path moviePath() {
    return directory.resolve("saved_movies.csv");
  }

  private static Movie movie(String identifier) {
    return new Movie(
        identifier, "Movie " + identifier, 2015, "", List.of(), Double.NaN, "Description");
  }

  /**
   * Minimal account-port fixture; deletions here model a future account feature's state changes.
   */
  private static final class MutableAccounts implements LoginUserDataAccessInterface {
    private final Map<String, User> users = new LinkedHashMap<>();
    private String currentUsername;

    private MutableAccounts() {
      save(new User("Alice", "alice-test-password"));
      save(new User("Bob", "bob-test-password"));
    }

    private void rename(String oldName, String newName) {
      final User user = users.remove(oldName);
      user.setName(newName);
      users.put(newName, user);
    }

    @Override
    public boolean existsByName(String username) {
      return users.containsKey(username);
    }

    @Override
    public void save(User user) {
      users.put(user.getName(), user);
    }

    @Override
    public User get(String username) {
      return users.get(username);
    }

    @Override
    public void setCurrentUsername(String username) {
      currentUsername = username;
    }

    @Override
    public String getCurrentUsername() {
      return currentUsername;
    }
  }
}
