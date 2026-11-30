package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.account.FileSavedMoviesDataAccessObject;
import data_access.account.FileUserDataAccessObject;
import entity.account.UserFactory;
import entity.movie.Movie;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.mainpage_overview.ProfileDataAccessException;

/** Connects real saved-movie storage to the existing profile data-access boundary. */
@Tag("integration")
class SavedMoviesProfileIntegrationTest {
  @TempDir Path directory;

  @Test
  void profileUsesAccountSpecificPersistedMoviesWhileRetainingTheExistingReviewsProvider() {
    final FileUserDataAccessObject accounts = accounts();
    accounts.setCurrentUsername("Toby");
    final Path path = directory.resolve("saved_movies.csv");
    final FileSavedMoviesDataAccessObject saved =
        new FileSavedMoviesDataAccessObject(path, accounts);
    final InMemoryProfileDataAccessObject existing =
        InMemoryProfileDataAccessObject.withSampleUser();
    final LoggedInUserProfileDataAccessObject profile =
        new LoggedInUserProfileDataAccessObject(accounts, existing, saved);
    assertEquals("Toby", profile.getCurrentUsername());
    assertTrue(profile.getSavedMovies("Toby").isEmpty(), "A new account has no sample saves.");
    final Movie movie =
        new Movie("13605", "Minions", 2015, null, List.of("animation"), Double.NaN, "A film.");
    saved.saveMovie("Toby", movie);
    assertEquals("13605", profile.getSavedMovies("Toby").get(0).getId());
    assertTrue(profile.getSavedMovies("Other").isEmpty());
    assertEquals(existing.getReviews("Toby"), profile.getReviews("Toby"));

    final FileSavedMoviesDataAccessObject reopened =
        new FileSavedMoviesDataAccessObject(path, accounts);
    final LoggedInUserProfileDataAccessObject afterRestart =
        new LoggedInUserProfileDataAccessObject(accounts, existing, reopened);
    assertEquals("Minions", afterRestart.getSavedMovies("Toby").get(0).getTitle());
    reopened.removeMovie("Toby", "13605");
    assertTrue(afterRestart.getSavedMovies("Toby").isEmpty());
  }

  @Test
  void storageFailuresAreTranslatedToTheExistingProfileException() {
    final FileUserDataAccessObject accounts = accounts();
    final FileSavedMoviesDataAccessObject unavailable =
        new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts) {
          @Override
          public List<Movie> getSavedMovies(String username) {
            throw new IllegalStateException("Storage unavailable");
          }
        };
    final LoggedInUserProfileDataAccessObject profile =
        new LoggedInUserProfileDataAccessObject(
            accounts, InMemoryProfileDataAccessObject.withSampleUser(), unavailable);
    assertThrows(ProfileDataAccessException.class, () -> profile.getSavedMovies("Toby"));
  }

  @Test
  void missingAccountsAreTranslatedToTheExistingProfileException() {
    final FileUserDataAccessObject accounts = accounts();
    final LoggedInUserProfileDataAccessObject profile =
        new LoggedInUserProfileDataAccessObject(
            accounts,
            InMemoryProfileDataAccessObject.withSampleUser(),
            new FileSavedMoviesDataAccessObject(directory.resolve("saved_movies.csv"), accounts));
    assertThrows(ProfileDataAccessException.class, () -> profile.getSavedMovies("missing"));
  }

  private FileUserDataAccessObject accounts() {
    final UserFactory users = new UserFactory();
    final FileUserDataAccessObject accounts =
        new FileUserDataAccessObject(directory.resolve("users.csv").toString(), users);
    accounts.save(users.create("Toby", "test-password"));
    accounts.save(users.create("Other", "test-password"));
    return accounts;
  }
}
