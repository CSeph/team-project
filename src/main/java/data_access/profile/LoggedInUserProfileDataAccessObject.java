package data_access.profile;

import entity.TriggerPreference;
import entity.account.User;
import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;
import use_case.account.login.LoginUserDataAccessInterface;
import use_case.mainpage_overview.OverviewDataAccessInterface;
import use_case.mainpage_overview.ProfileDataAccessException;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/** Combines the active account session with an interchangeable profile provider. */
public class LoggedInUserProfileDataAccessObject implements OverviewDataAccessInterface {

  private final LoginUserDataAccessInterface accounts;
  private final OverviewDataAccessInterface profileData;
  private final SavedMoviesDataAccessInterface savedMovies;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param accounts account provider that owns the current login session
   * @param profileData provider of profile contents
   */
  public LoggedInUserProfileDataAccessObject(
      LoginUserDataAccessInterface accounts, OverviewDataAccessInterface profileData) {
    this(accounts, profileData, null);
  }

  /** Connects persistent saved movies while retaining the existing reviews provider. */
  public LoggedInUserProfileDataAccessObject(
      LoginUserDataAccessInterface accounts,
      OverviewDataAccessInterface profileData,
      SavedMoviesDataAccessInterface savedMovies) {
    this.accounts = accounts;
    this.profileData = profileData;
    this.savedMovies = savedMovies;
  }

  @Override
  public String getCurrentUsername() {
    return accounts.getCurrentUsername();
  }

  @Override
  public List<String> getTriggerPreferenceSummaries(String username) {
    final User user = accounts.get(username);
    if (user == null) {
      throw new ProfileDataAccessException("The profile account does not exist.");
    }
    final List<String> summaries = new ArrayList<>();
    for (TriggerPreference preference : user.getAccountInfo().getPreferences().values()) {
      if (preference.isSelected()) {
        summaries.add(
            preference.getCategory().getDisplayName()
                + ": "
                + preference.getSeverityThreshold()
                + ", "
                + preference.getWarningResponse());
      }
    }
    summaries.sort(String.CASE_INSENSITIVE_ORDER);
    return summaries;
  }

  @Override
  public List<String> getReviews(String username) {
    return profileData.getReviews(username);
  }

  @Override
  public List<Movie> getSavedMovies(String username) {
    if (savedMovies == null) {
      return profileData.getSavedMovies(username);
    }
    try {
      return savedMovies.getSavedMovies(username);
    } catch (IllegalStateException | IllegalArgumentException error) {
      throw new ProfileDataAccessException("Cannot load saved movies. Please try again.");
    }
  }
}
