package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import data_access.movie.SampleMovies;
import entity.TriggerProfile;
import entity.account.UserFactory;
import entity.movie.Movie;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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
  @TempDir Path directory;
  private FileUserDataAccessObject accounts;
  private FileSavedMoviesDataAccessObject movies;
  private InMemoryProfileDataAccessObject sample;
  private OverviewDataAccessInterface original;
  private SavedMoviesProfileDataAccessObject profile;

  @BeforeEach
  void prepareSharedProfile() {
    final UserFactory users = new UserFactory();
    accounts = new FileUserDataAccessObject(directory.resolve("users.csv").toString(), users);
    accounts.save(users.create("Toby", "test-password"));
    accounts.save(users.create("Sarina", "other-password"));
    movies = new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts);
    sample =
        new InMemoryProfileDataAccessObject(
            "fixture-session",
            List.of("Existing preference summary"),
            List.of("Existing review"),
            SampleMovies.all());
    original = new LoggedInUserProfileDataAccessObject(accounts, sample);
    profile = new SavedMoviesProfileDataAccessObject(original, movies);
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
    accounts.setCurrentUsername("Toby");
    assertEquals("Toby", profile.getCurrentUsername());
    assertEquals(
        original.getTriggerPreferenceSummaries("Toby"),
        profile.getTriggerPreferenceSummaries("Toby"));
    assertEquals(original.getReviews("Toby"), profile.getReviews("Toby"));
    assertTrue(profile.getSavedMovies("Toby").isEmpty());
    assertFalse(Files.exists(directory.resolve("saved_movies.csv")));

    movies.saveMovie("Toby", movie("13605", "Minions"));
    assertEquals("13605", profile.getSavedMovies("Toby").get(0).getId());
    assertEquals(sampleMovies, original.getSavedMovies("Toby"));
    assertEquals("fixture-session", sample.getCurrentUsername());
    assertEquals(
        List.of("Existing preference summary"), profile.getTriggerPreferenceSummaries("Toby"));
    assertEquals(List.of("Existing review"), profile.getReviews("Toby"));

    accounts.setCurrentUsername(null);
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
    movies.saveMovie("Toby", movie("13605", "Minions"));
    movies.saveMovie("Sarina", movie("13606", "Another movie"));
    final FileSavedMoviesDataAccessObject reopened =
        new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts);
    final SavedMoviesProfileDataAccessObject persisted =
        new SavedMoviesProfileDataAccessObject(original, reopened);

    assertEquals("13605", persisted.getSavedMovies("Toby").get(0).getId());
    assertEquals("13606", persisted.getSavedMovies("Sarina").get(0).getId());
    reopened.removeMovie("Toby", "13605");
    assertTrue(persisted.getSavedMovies("Toby").isEmpty());
    assertEquals("13606", persisted.getSavedMovies("Sarina").get(0).getId());
    final FileSavedMoviesDataAccessObject finalReload =
        new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts);
    assertTrue(finalReload.getSavedMovies("Toby").isEmpty());
    assertEquals("13606", finalReload.getSavedMovies("Sarina").get(0).getId());
    assertEquals(SampleMovies.all().size(), original.getSavedMovies("Toby").size());
  }

  /**
   * Checks behavior with a signed-in account with a saved movie and existing profile fields.
   *
   * <ul>
   *   <li>Input: a signed-in account with a saved movie and existing profile fields.
   *   <li>Action: rename the account through the settings provider and reopen storage.
   *   <li>Output: saved ownership follows the new name while preferences and reviews still delegate
   *       unchanged.
   * </ul>
   */
  @Test
  void existingAccountRenameRetainsItsSavedCollectionAndOtherProfileFields() throws Exception {
    accounts.setCurrentUsername("Toby");
    movies.saveMovie("Toby", movie("13605", "Minions"));
    final List<Movie> samplesBefore = original.getSavedMovies("Toby");
    final TriggerProfile preferences = new TriggerProfile(accounts.getTriggerProfile("Toby"));
    accounts.saveAccountSettings("Toby", "Renamed", null, null, preferences);

    assertEquals("Renamed", profile.getCurrentUsername());
    assertEquals("13605", profile.getSavedMovies("Renamed").get(0).getId());
    assertEquals(
        List.of("Existing preference summary"), profile.getTriggerPreferenceSummaries("Renamed"));
    assertEquals(List.of("Existing review"), profile.getReviews("Renamed"));
    assertEquals(samplesBefore, original.getSavedMovies("Renamed"));

    final FileUserDataAccessObject reopenedAccounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), new UserFactory());
    final FileSavedMoviesDataAccessObject reopenedMovies =
        new FileSavedMoviesDataAccessObject(
            directory.resolve("saved_movies.csv"), reopenedAccounts);
    assertEquals("13605", reopenedMovies.getSavedMovies("Renamed").get(0).getId());
    assertNull(reopenedAccounts.get("Toby"));
  }

  /**
   * Checks behavior with a valid profile session and null, blank, or absent account names.
   *
   * <ul>
   *   <li>Input: a valid profile session and null, blank, or absent account names.
   *   <li>Action: request each invalid account's saved collection.
   *   <li>Output: safe profile errors are returned without altering session, sample data, or files.
   * </ul>
   */
  @Test
  void missingAccountsBecomeProfileFailuresWithoutChangingTheOriginalProvider() {
    accounts.setCurrentUsername("Toby");
    final List<Movie> samplesBefore = original.getSavedMovies("Toby");
    for (String missing : new String[] {null, "", "  ", "Missing"}) {
      final ProfileDataAccessException failure =
          assertThrows(ProfileDataAccessException.class, () -> profile.getSavedMovies(missing));
      assertEquals("Cannot load saved movies. Please try again.", failure.getMessage());
    }
    assertEquals("Toby", profile.getCurrentUsername());
    assertEquals(samplesBefore, original.getSavedMovies("Toby"));
    assertFalse(Files.exists(directory.resolve("saved_movies.csv")));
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
    accounts.setCurrentUsername("Toby");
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
    assertFalse(Files.exists(directory.resolve("saved_movies.csv")));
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
    accounts.setCurrentUsername("Toby");
    for (List<Movie> collection : Arrays.<List<Movie>>asList(null, Arrays.asList((Movie) null))) {
      final SavedMoviesProfileDataAccessObject invalid =
          new SavedMoviesProfileDataAccessObject(original, readOnlyMovies(() -> collection));

      assertThrows(ProfileDataAccessException.class, () -> invalid.getSavedMovies("Toby"));
      assertOverviewFailureView(invalid);
    }
    assertFalse(Files.exists(directory.resolve("saved_movies.csv")));
  }

  private static Stream<RuntimeException> storageFailures() {
    return Stream.of(
        new IllegalStateException("private storage path is unavailable"),
        new IllegalArgumentException("private account lookup details"),
        new MovieNotFoundException(),
        new MovieDataAccessException("private provider diagnostics"),
        new IllegalStateException("private CSV path", new IOException("private disk failure")),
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
