package data_access.profile;

import data_access.supabase.SupabaseAuthDataAccessObject;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.movie.Movie;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.mainpage_overview.OverviewDataAccessInterface;

/**
 * Profile data for whoever is logged in right now.
 *
 * <p>The username and user id come from the Supabase authentication session. Trigger preferences
 * come from the saved trigger profile, the profile picture from the local picture store, and
 * reviews from the user's community activity when a source for it is given, and saved movies from
 * their existing data source.
 *
 * <p>The session is reached through two small functions instead of the Supabase class itself, so
 * this class can be tested without a network.
 */
public class LoggedInUserProfileDataAccessObject implements OverviewDataAccessInterface {

  private final Supplier<String> currentUsername;
  private final Supplier<String> currentUserId;
  private final TriggerProfileDataAccessInterface triggerProfiles;
  private final OverviewDataAccessInterface profileData;
  private final LocalProfilePictureStore profilePictures;
  private final Function<String, List<String>> reviews;

  /**
   * Creates the data access object without a picture store.
   *
   * @param accounts Supabase authentication and session storage
   * @param triggerProfiles source of saved trigger preferences
   * @param profileData source of reviews and saved movies
   */
  public LoggedInUserProfileDataAccessObject(
      SupabaseAuthDataAccessObject accounts,
      TriggerProfileDataAccessInterface triggerProfiles,
      OverviewDataAccessInterface profileData) {

    this(accounts, triggerProfiles, profileData, null);
  }

  /**
   * Creates the data access object.
   *
   * @param accounts Supabase authentication and session storage
   * @param triggerProfiles source of saved trigger preferences
   * @param profileData source of reviews and saved movies
   * @param profilePictures where profile pictures are kept, or null for none
   */
  public LoggedInUserProfileDataAccessObject(
      SupabaseAuthDataAccessObject accounts,
      TriggerProfileDataAccessInterface triggerProfiles,
      OverviewDataAccessInterface profileData,
      LocalProfilePictureStore profilePictures) {

    this(
        accounts::getCurrentUsername,
        accounts::getCurrentUserId,
        triggerProfiles,
        profileData,
        profilePictures);
  }

  /**
   * Creates the data access object with the user's real community activity as their reviews.
   *
   * @param accounts Supabase authentication and session storage
   * @param triggerProfiles source of saved trigger preferences
   * @param profileData source of saved movies
   * @param profilePictures where profile pictures are kept, or null for none
   * @param reviews gives the signed-in user's review lines for a username
   */
  public LoggedInUserProfileDataAccessObject(
      SupabaseAuthDataAccessObject accounts,
      TriggerProfileDataAccessInterface triggerProfiles,
      OverviewDataAccessInterface profileData,
      LocalProfilePictureStore profilePictures,
      Function<String, List<String>> reviews) {

    this(
        accounts::getCurrentUsername,
        accounts::getCurrentUserId,
        triggerProfiles,
        profileData,
        profilePictures,
        Objects.requireNonNull(reviews));
  }

  /**
   * Creates the data access object from two functions that describe the session.
   *
   * @param currentUsername gives the logged-in username, or null when nobody is logged in
   * @param currentUserId gives the logged-in user's id, or null when nobody is logged in
   * @param triggerProfiles source of saved trigger preferences
   * @param profileData source of reviews and saved movies
   * @param profilePictures where profile pictures are kept, or null for none
   */
  public LoggedInUserProfileDataAccessObject(
      Supplier<String> currentUsername,
      Supplier<String> currentUserId,
      TriggerProfileDataAccessInterface triggerProfiles,
      OverviewDataAccessInterface profileData,
      LocalProfilePictureStore profilePictures) {

    this(currentUsername, currentUserId, triggerProfiles, profileData, profilePictures, null);
  }

  /**
   * Creates the data access object from functions that describe the session and the reviews.
   *
   * @param currentUsername gives the logged-in username, or null when nobody is logged in
   * @param currentUserId gives the logged-in user's id, or null when nobody is logged in
   * @param triggerProfiles source of saved trigger preferences
   * @param profileData source of saved movies, and of reviews when {@code reviews} is null
   * @param profilePictures where profile pictures are kept, or null for none
   * @param reviews gives the signed-in user's review lines, or null to use {@code profileData}
   */
  public LoggedInUserProfileDataAccessObject(
      Supplier<String> currentUsername,
      Supplier<String> currentUserId,
      TriggerProfileDataAccessInterface triggerProfiles,
      OverviewDataAccessInterface profileData,
      LocalProfilePictureStore profilePictures,
      Function<String, List<String>> reviews) {

    this.currentUsername = Objects.requireNonNull(currentUsername);
    this.currentUserId = Objects.requireNonNull(currentUserId);
    this.triggerProfiles = triggerProfiles;
    this.profileData = profileData;
    this.profilePictures = profilePictures;
    this.reviews = reviews;
  }

  /**
   * Gets the username from the current Supabase session.
   *
   * @return the current username, or null if nobody is logged in
   */
  @Override
  public String getCurrentUsername() {
    return currentUsername.get();
  }

  /**
   * Gets the logged-in user's profile picture from the picture store.
   *
   * @param username current username
   * @return the picture's file path, or null when there is none
   */
  @Override
  public String getProfilePicturePath(String username) {

    if (profilePictures == null) {
      return profileData.getProfilePicturePath(username);
    }

    return profilePictures.find(currentUserId.get());
  }

  /**
   * Gets the selected trigger preference summaries.
   *
   * @param username current username
   * @return readable preference summaries
   */
  @Override
  public List<String> getTriggerPreferenceSummaries(String username) {

    if (triggerProfiles == null) {
      return profileData.getTriggerPreferenceSummaries(username);
    }

    final TriggerProfile profile;

    try {
      profile = triggerProfiles.getTriggerProfile(username);
    } catch (IllegalArgumentException exception) {
      // A new user may not have created trigger preferences yet.
      return new ArrayList<>();
    }

    final List<TriggerPreference> chosen = new ArrayList<>();

    if (profile != null) {
      for (TriggerPreference preference : profile.getPreferences().values()) {

        if (preference.isSelected()) {
          chosen.add(preference);
        }
      }
    }

    chosen.sort(Comparator.comparing(preference -> preference.getCategory().getDisplayName()));

    final List<String> summaries = new ArrayList<>();

    for (TriggerPreference preference : chosen) {
      summaries.add(summarize(preference));
    }

    return summaries;
  }

  /**
   * Gets the user's reviews: the warnings they added and the reviews they gave.
   *
   * <p>Only the signed-in user's own activity is returned; asking for anyone else gives an empty
   * list.
   *
   * @param username current username
   * @return "movie: note" lines, newest first
   */
  @Override
  public List<String> getReviews(String username) {
    if (reviews == null) {
      return profileData.getReviews(username);
    }
    if (username == null || !username.equals(currentUsername.get())) {
      return List.of();
    }
    return reviews.apply(username);
  }

  /**
   * Gets the user's saved movies.
   *
   * @param username current username
   * @return saved movies
   */
  @Override
  public List<Movie> getSavedMovies(String username) {
    return profileData.getSavedMovies(username);
  }

  /**
   * Turns one preference into a readable summary.
   *
   * @param preference the saved preference
   * @return a readable one-line summary
   */
  private static String summarize(TriggerPreference preference) {

    return preference.getCategory().getDisplayName()
        + ": "
        + readable(preference.getSeverityThreshold())
        + " threshold, "
        + readable(preference.getWarningResponse()).toLowerCase(Locale.ROOT);
  }

  /**
   * Converts an enum value into readable text.
   *
   * @param value enum value
   * @return readable text
   */
  private static String readable(Enum<?> value) {

    final String words = value.name().replace('_', ' ').toLowerCase(Locale.ROOT);

    return Character.toUpperCase(words.charAt(0)) + words.substring(1);
  }
}
