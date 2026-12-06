package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.account.SupabaseSavedMoviesDataAccessObject;
import data_access.movie.SampleMovies;
import entity.movie.Movie;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import support.SavedMovieCloudFixture;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.mainpage_overview.OverviewDataAccessInterface;
import use_case.mainpage_overview.OverviewInteractor;
import use_case.mainpage_overview.OverviewOutputBoundary;
import use_case.mainpage_overview.OverviewOutputData;
import use_case.mainpage_overview.ProfileDataAccessException;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.search_movie.MovieNotFoundException;

/** Verifies the saved collection decorates the shared profile without replacing other fields. */
@Tag("integration")
class SavedMoviesProfileIntegrationTest {
  private SavedMovieCloudFixture cloud;
  private SupabaseSavedMoviesDataAccessObject movies;
  private InMemoryProfileDataAccessObject sample;
  private OverviewDataAccessInterface original;
  private SavedMoviesProfileDataAccessObject profile;

  /** Supplies real saved-movie HTTP storage and the current profile's existing session ports. */
  @BeforeEach
  void prepareSharedProfile() throws Exception {
    cloud = new SavedMovieCloudFixture();
    movies = cloud.store();
    sample =
        new InMemoryProfileDataAccessObject(
            "fixture-session",
            List.of("Existing preference summary"),
            List.of("Existing review"),
            SampleMovies.all());
    original =
        new LoggedInUserProfileDataAccessObject(
            cloud.auth()::getCurrentUsername, cloud.auth()::getCurrentUserId, null, sample, null);
    profile = new SavedMoviesProfileDataAccessObject(original, movies);
  }

  /** Stops the loopback backend; no real account records or files are read. */
  @AfterEach
  void closeProject() {
    cloud.close();
  }

  /**
   * Checks behavior with the existing profile provider decorated with a separate saved-movie store.
   *
   * <ul>
   *   <li>Input: the existing profile provider decorated with a separate saved-movie store.
   *   <li>Action: save a real movie and switch the account session.
   *   <li>Output: only saved cards change while session, preferences, reviews, and the original
   *       provider retain their contracts.
   * </ul>
   */
  @Test
  void savedMoviesReplaceOnlyTheSampleCardsWhileSessionPreferencesAndReviewsAreDelegated() {
    final List<Movie> sampleMovies = original.getSavedMovies("Toby");
    assertFalse(sampleMovies.isEmpty());
    assertNull(profile.getCurrentUsername());
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    assertEquals("Toby", profile.getCurrentUsername());
    assertEquals(
        original.getTriggerPreferenceSummaries("Toby"),
        profile.getTriggerPreferenceSummaries("Toby"));
    assertEquals(original.getReviews("Toby"), profile.getReviews("Toby"));
    assertTrue(profile.getSavedMovies("Toby").isEmpty());
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.BOB).isEmpty());

    movies.saveMovie("Toby", movie("13605", "Minions"));
    assertEquals("13605", profile.getSavedMovies("Toby").get(0).getId());
    assertEquals(sampleMovies, original.getSavedMovies("Toby"));
    assertEquals("fixture-session", sample.getCurrentUsername());
    assertEquals(
        List.of("Existing preference summary"), profile.getTriggerPreferenceSummaries("Toby"));
    assertEquals(List.of("Existing review"), profile.getReviews("Toby"));

    cloud.signOut();
    assertNull(profile.getCurrentUsername());
    assertEquals("fixture-session", sample.getCurrentUsername());
  }

  /**
   * Checks behavior with two accounts with different persisted saved movies.
   *
   * <ul>
   *   <li>Input: two accounts with different persisted saved movies.
   *   <li>Action: reopen the store and remove one account's movie.
   *   <li>Output: the correct collection becomes empty while the other account and sample provider
   *       remain unchanged.
   * </ul>
   */
  @Test
  void accountCollectionsRemainSeparateAfterReloadAndRemoval() {
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    movies.saveMovie("Toby", movie("13605", "Minions"));
    cloud.signIn(SavedMovieCloudFixture.BOB, "Sarina");
    movies.saveMovie("Sarina", movie("13606", "Another movie"));
    final SupabaseSavedMoviesDataAccessObject reopened = cloud.store();
    final SavedMoviesProfileDataAccessObject persisted =
        new SavedMoviesProfileDataAccessObject(original, reopened);

    assertEquals("13606", persisted.getSavedMovies("Sarina").get(0).getId());
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    assertEquals("13605", persisted.getSavedMovies("Toby").get(0).getId());
    reopened.removeMovie("Toby", "13605");
    assertTrue(persisted.getSavedMovies("Toby").isEmpty());
    assertTrue(cloud.store().getSavedMovies("Toby").isEmpty());
    cloud.signIn(SavedMovieCloudFixture.BOB, "Sarina");
    assertEquals("13606", cloud.store().getSavedMovies("Sarina").get(0).getId());
    assertEquals(SampleMovies.all().size(), original.getSavedMovies("Toby").size());
  }

  /**
   * Checks behavior with a signed-in account with a saved movie and existing profile fields.
   *
   * <ul>
   *   <li>Input: a signed-in account with a saved movie and existing profile fields.
   *   <li>Action: rename the account through the settings provider and recreate the cloud storage
   *       adapter.
   *   <li>Output: saved ownership follows the new name while preferences and reviews still delegate
   *       unchanged.
   * </ul>
   */
  @Test
  void existingAccountRenameRetainsItsSavedCollectionAndOtherProfileFields() throws Exception {
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    movies.saveMovie("Toby", movie("13605", "Minions"));
    final List<Movie> samplesBefore = original.getSavedMovies("Toby");
    cloud.auth().updateCurrentUsername("Renamed");

    assertEquals("Renamed", profile.getCurrentUsername());
    assertEquals("13605", profile.getSavedMovies("Renamed").get(0).getId());
    assertEquals(
        List.of("Existing preference summary"), profile.getTriggerPreferenceSummaries("Renamed"));
    assertEquals(List.of("Existing review"), profile.getReviews("Renamed"));
    assertEquals(samplesBefore, original.getSavedMovies("Renamed"));
    assertEquals("13605", cloud.store().getSavedMovies("Renamed").get(0).getId());
    assertThrows(ProfileDataAccessException.class, () -> profile.getSavedMovies("Toby"));
  }

  /**
   * Checks behavior with a valid profile session and null, blank, or absent account names.
   *
   * <ul>
   *   <li>Input: a valid profile session and null, blank, or absent account names.
   *   <li>Action: request each invalid or mismatched account's saved collection.
   *   <li>Output: safe profile errors are returned without altering session, sample data, or
   *       committed rows.
   * </ul>
   */
  @Test
  void missingAccountsBecomeProfileFailuresWithoutChangingTheOriginalProvider() {
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    final List<Movie> samplesBefore = original.getSavedMovies("Toby");
    for (String missing : new String[] {null, "", "  ", "Missing"}) {
      final ProfileDataAccessException failure =
          assertThrows(ProfileDataAccessException.class, () -> profile.getSavedMovies(missing));
      assertEquals("Cannot load saved movies. Please try again.", failure.getMessage());
    }
    assertEquals("Toby", profile.getCurrentUsername());
    assertEquals(samplesBefore, original.getSavedMovies("Toby"));
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.BOB).isEmpty());
  }

  /**
   * Checks behavior with a saved-movie port throwing private storage or account diagnostics.
   *
   * <ul>
   *   <li>Input: a saved-movie port throwing private storage or account diagnostics.
   *   <li>Action: retrieve its collection through the profile decorator.
   *   <li>Output: the safe profile failure view is prepared without writes or changes to other
   *       profile fields, including when the movie provider reports its missing-item/404 result.
   * </ul>
   *
   * @param cause simulated storage failure supplied by the fixture
   */
  @ParameterizedTest
  @MethodSource("storageFailures")
  void retrievalFailuresAreTranslatedWithoutAffectingSessionPreferencesOrReviews(
      RuntimeException cause) {
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    final SavedMoviesDataAccessInterface broken =
        readOnlyMovies(
            () -> {
              throw cause;
            });
    final SavedMoviesProfileDataAccessObject failing =
        new SavedMoviesProfileDataAccessObject(original, broken);
    final ProfileDataAccessException failure =
        assertThrows(ProfileDataAccessException.class, () -> failing.getSavedMovies("Toby"));
    assertEquals("Cannot load saved movies. Please try again.", failure.getMessage());
    assertFalse(failure.getMessage().contains("private"));
    assertOverviewFailureView(failing);
    assertEquals("Toby", failing.getCurrentUsername());
    assertEquals(
        original.getTriggerPreferenceSummaries("Toby"),
        failing.getTriggerPreferenceSummaries("Toby"));
    assertEquals(original.getReviews("Toby"), failing.getReviews("Toby"));
    assertEquals(SampleMovies.all().size(), original.getSavedMovies("Toby").size());
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.BOB).isEmpty());
  }

  /**
   * Scenario: missing or malformed collection results must not crash the existing overview screen.
   *
   * <ul>
   *   <li>Input: an active profile and a saved-movie port returning null or containing a null
   *       movie.
   *   <li>Action: load the collection through the decorator and existing overview use case.
   *   <li>Output: invalid snapshots raise ProfileDataAccessException and prepare the failure view.
   * </ul>
   */
  @Test
  void invalidCollectionSnapshotsPrepareTheExistingProfileFailureView() {
    cloud.signIn(SavedMovieCloudFixture.ALICE, "Toby");
    for (List<Movie> collection : Arrays.<List<Movie>>asList(null, Arrays.asList((Movie) null))) {
      final SavedMoviesProfileDataAccessObject invalid =
          new SavedMoviesProfileDataAccessObject(original, readOnlyMovies(() -> collection));

      assertThrows(ProfileDataAccessException.class, () -> invalid.getSavedMovies("Toby"));
      assertOverviewFailureView(invalid);
    }
    assertTrue(cloud.savedIds(SavedMovieCloudFixture.BOB).isEmpty());
  }

  /**
   * Scenario: adding saved-movie storage must preserve a teammate's profile-picture lookup.
   *
   * <ul>
   *   <li>Input: an existing overview provider with a nonempty picture path.
   *   <li>Action: request that field through the saved-movie decorator.
   *   <li>Output: the original path is forwarded without a cloud read or modification.
   * </ul>
   */
  @Test
  void profilePictureStillComesFromTheWrappedProviderWithoutReadingSavedMovies() {
    final OverviewDataAccessInterface withPicture =
        new InMemoryProfileDataAccessObject("Toby", List.of(), List.of(), List.of()) {
          @Override
          public String getProfilePicturePath(String username) {
            return "/fixture/pictures/toby.png";
          }
        };
    final SavedMoviesProfileDataAccessObject decorated =
        new SavedMoviesProfileDataAccessObject(withPicture, movies);
    final int before = cloud.storageRequests();

    assertEquals("/fixture/pictures/toby.png", decorated.getProfilePicturePath("Toby"));
    assertEquals(before, cloud.storageRequests());
  }

  private static Stream<RuntimeException> storageFailures() {
    return Stream.of(
        new IllegalStateException("private storage path is unavailable"),
        new IllegalArgumentException("private account lookup details"),
        new MovieNotFoundException(),
        new MovieDataAccessException("private provider diagnostics"),
        new IllegalStateException(
            "private backend path", new IOException("private connection failure")),
        new UncheckedIOException(new IOException("private storage")));
  }

  private static SavedMoviesDataAccessInterface readOnlyMovies(Supplier<List<Movie>> retrieval) {
    return new SavedMoviesDataAccessInterface() {
      @Override
      public String getCurrentUsername() {
        return "unused movie-store session";
      }

      @Override
      public List<Movie> getSavedMovies(String username) {
        return retrieval.get();
      }

      @Override
      public void saveMovie(String username, Movie movie) {
        throw new AssertionError("Profile retrieval must not save a movie.");
      }

      @Override
      public void removeMovie(String username, String movieId) {
        throw new AssertionError("Profile retrieval must not remove a movie.");
      }
    };
  }

  private static void assertOverviewFailureView(OverviewDataAccessInterface profile) {
    final AtomicReference<String> message = new AtomicReference<>();
    new OverviewInteractor(
            profile,
            new OverviewOutputBoundary() {
              @Override
              public void prepareSuccessView(OverviewOutputData outputData) {
                fail("An invalid collection must not prepare profile success.");
              }

              @Override
              public void prepareFailView(String errorMessage) {
                message.set(errorMessage);
              }

              @Override
              public void prepareNotLoggedInView() {
                fail("The fixture already has an active account.");
              }

              @Override
              public void switchToSearchView() {
                fail("Loading a failed collection must not change navigation.");
              }
            })
        .execute();
    assertEquals(OverviewInteractor.LOAD_FAILED_MESSAGE, message.get());
  }

  private static Movie movie(String id, String title) {
    return new Movie(id, title, 2015, null, List.of("Animation"), Double.NaN, "Description");
  }
}
