package data_access.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import support.SavedMovieCloudFixture;

/**
 * Verifies account resets and renames against UUID-owned cloud storage rather than old CSV joins.
 *
 * <p>The loopback contract retains rows independently of adapter/application sessions. Account
 * deletion is simulated by the fixture; these tests do not assert that hosted SQL policies ran.
 */
@Tag("integration")
class SavedMoviesAccountResetIntegrationTest {
  private SavedMovieCloudFixture cloud;

  /** Creates isolated Auth and movie endpoints with Alice signed in. */
  @BeforeEach
  void createAccounts() throws Exception {
    cloud = new SavedMovieCloudFixture();
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Alice");
  }

  /** Discards only synthetic backend records after each scenario. */
  @AfterEach
  void closeProject() {
    cloud.close();
  }

  /**
   * Scenario: closing and recreating the persistence adapter must not reset the user's movies.
   *
   * <ul>
   *   <li>Input: Alice saves a movie using one authenticated adapter.
   *   <li>Action: sign out, sign back into the same UUID, and construct another adapter.
   *   <li>Output: the saved metadata remains available and repeated removal persists.
   * </ul>
   */
  @Test
  void sameAccountKeepsSavedMoviesAfterSignOutAndAdapterRestart() {
    cloud.store().saveMovie("Alice", movie("42"));
    cloud.signOut();
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Alice");

    final SupabaseSavedMoviesDataAccessObject restarted = cloud.store();
    assertEquals("42", restarted.getSavedMovies("Alice").get(0).getId());
    restarted.removeMovie("Alice", "42");
    cloud.store().removeMovie("Alice", "42");
    assertTrue(cloud.store().getSavedMovies("Alice").isEmpty());
  }

  /**
   * Scenario: changing a display username must retain the original UUID's saved collection.
   *
   * <ul>
   *   <li>Input: Alice saves a movie and receives a renamed session for the same Auth UUID.
   *   <li>Action: read and remove through the new username, then recreate the adapter.
   *   <li>Output: ownership survives the rename and the obsolete username is rejected.
   * </ul>
   */
  @Test
  void renamedUsernameKeepsTheSameUuidCollectionWithoutMigratingRows() {
    cloud.store().saveMovie("Alice", movie("42"));
    cloud.auth().updateCurrentUsername("Renamed");

    assertEquals("42", cloud.store().getSavedMovies("Renamed").get(0).getId());
    assertThrows(IllegalStateException.class, () -> cloud.store().getSavedMovies("Alice"));
    cloud.store().removeMovie("Renamed", "42");
    assertTrue(cloud.store().getSavedMovies("Renamed").isEmpty());
  }

  /**
   * Scenario: a replacement account using a deleted username must not inherit the old collection.
   *
   * <ul>
   *   <li>Input: Alice and Bob each save a movie before the fixture deletes Alice's UUID.
   *   <li>Action: create a replacement Alice with a different UUID and read both collections.
   *   <li>Output: replacement Alice starts empty while Bob's saved movie remains unchanged.
   * </ul>
   */
  @Test
  void replacementAccountWithTheSameUsernameCannotInheritDeletedOwnersMovies() {
    cloud.store().saveMovie("Alice", movie("42"));
    cloud.signIn(SavedMovieCloudFixture.BOB, "Bob");
    cloud.store().saveMovie("Bob", movie("43"));
    cloud.deleteAccount(SavedMovieCloudFixture.ALICE);
    final UUID replacement = UUID.fromString("33333333-3333-4333-8333-333333333333");
    cloud.signIn(replacement, "Alice");

    assertTrue(cloud.store().getSavedMovies("Alice").isEmpty());
    cloud.store().saveMovie("Alice", movie("44"));
    assertEquals(List.of("44"), cloud.savedIds(replacement));
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.ALICE).isEmpty());
    cloud.signIn(SavedMovieCloudFixture.BOB, "Bob");
    assertEquals("43", cloud.store().getSavedMovies("Bob").get(0).getId());
  }

  /**
   * Scenario: an account removed on the backend can still have a stale local Auth snapshot.
   *
   * <ul>
   *   <li>Input: Alice saves a movie and the fixture removes her account-owned rows.
   *   <li>Action: attempt reads, saves, and removals using the stale session.
   *   <li>Output: each rejected backend operation raises a controlled persistence failure.
   * </ul>
   */
  @Test
  void deletedAccountCannotUseItsStaleSessionToRecreateSavedMovies() {
    cloud.store().saveMovie("Alice", movie("42"));
    cloud.deleteAccount(SavedMovieCloudFixture.ALICE);

    assertThrows(IllegalStateException.class, () -> cloud.store().getSavedMovies("Alice"));
    assertThrows(IllegalStateException.class, () -> cloud.store().saveMovie("Alice", movie("43")));
    assertThrows(IllegalStateException.class, () -> cloud.store().removeMovie("Alice", "42"));
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.ALICE).isEmpty());
  }

  /**
   * Scenario: sign-out and expired Auth responses must fail before sending storage requests.
   *
   * <ul>
   *   <li>Input: an adapter whose original user signed out or signed in with an expired token.
   *   <li>Action: attempt every collection operation under the old username.
   *   <li>Output: the adapter rejects each operation without creating or deleting any rows.
   * </ul>
   */
  @Test
  void signedOutAndExpiredSessionsCannotReadSaveOrRemoveMovies() {
    cloud.signOut();
    final int before = cloud.storageRequests();
    assertUnavailableSession();
    cloud.expireNextSession();
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Alice");
    assertUnavailableSession();
    assertEquals(before, cloud.storageRequests());
  }

  /**
   * Scenario: a backend outage must preserve previously committed rows until a retry succeeds.
   *
   * <ul>
   *   <li>Input: Alice has one saved movie and storage starts responding with HTTP 503.
   *   <li>Action: try to save another movie and remove the original, then restore storage.
   *   <li>Output: failed writes leave the original row intact and a later removal persists.
   * </ul>
   */
  @Test
  void unavailableBackendPreservesExistingMoviesAndAllowsRetryAfterRecovery() {
    cloud.store().saveMovie("Alice", movie("42"));
    cloud.failStorageWith(503);

    assertThrows(IllegalStateException.class, () -> cloud.store().saveMovie("Alice", movie("43")));
    assertThrows(IllegalStateException.class, () -> cloud.store().removeMovie("Alice", "42"));
    assertEquals(List.of("42"), cloud.savedIds(SavedMovieCloudFixture.ALICE));
    cloud.failStorageWith(0);
    assertEquals("42", cloud.store().getSavedMovies("Alice").get(0).getId());
    cloud.store().removeMovie("Alice", "42");
    assertTrue(cloud.store().getSavedMovies("Alice").isEmpty());
  }

  private void assertUnavailableSession() {
    assertThrows(IllegalStateException.class, () -> cloud.store().getSavedMovies("Alice"));
    assertThrows(IllegalStateException.class, () -> cloud.store().saveMovie("Alice", movie("42")));
    assertThrows(IllegalStateException.class, () -> cloud.store().removeMovie("Alice", "42"));
  }

  private static Movie movie(String identifier) {
    return new Movie(identifier, "Movie " + identifier, 2015, null, List.of(), Double.NaN, null);
  }
}
