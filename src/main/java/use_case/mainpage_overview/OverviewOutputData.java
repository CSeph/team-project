package use_case.mainpage_overview;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.search_movie.MovieResult;

/** Profile contents passed from the overview use case to its presenter. */
public class OverviewOutputData {

  private final String username;
  private final List<String> triggerPreferences;
  private final List<String> reviews;
  private final List<MovieResult> savedMovies;
  private final String profilePicturePath;

  /**
   * Copies profile contents for presentation when no picture path is available.
   *
   * @param username signed-in username
   * @param triggerPreferences readable descriptions of the saved selections
   * @param reviews available review descriptions
   * @param savedMovies saved movies converted into presentation results
   */
  public OverviewOutputData(
      String username,
      List<String> triggerPreferences,
      List<String> reviews,
      List<MovieResult> savedMovies) {
    this(username, triggerPreferences, reviews, savedMovies, null);
  }

  /**
   * Creates the output data including the user's profile picture.
   *
   * @param username the logged-in user
   * @param triggerPreferences readable trigger preference lines
   * @param reviews the user's reviews
   * @param savedMovies the user's saved movies
   * @param profilePicturePath where the profile picture is stored, or null if there is none
   */
  public OverviewOutputData(
      String username,
      List<String> triggerPreferences,
      List<String> reviews,
      List<MovieResult> savedMovies,
      String profilePicturePath) {
    this.username = username;
    this.triggerPreferences = new ArrayList<>(triggerPreferences);
    this.reviews = new ArrayList<>(reviews);
    this.savedMovies = new ArrayList<>(savedMovies);
    this.profilePicturePath = profilePicturePath;
  }

  public String getUsername() {
    return username;
  }

  public List<String> getTriggerPreferences() {
    return Collections.unmodifiableList(triggerPreferences);
  }

  public List<String> getReviews() {
    return Collections.unmodifiableList(reviews);
  }

  public List<MovieResult> getSavedMovies() {
    return Collections.unmodifiableList(savedMovies);
  }

  /**
   * Returns where the user's profile picture is stored.
   *
   * @return the picture's file path, or null when the user has no picture
   */
  public String getProfilePicturePath() {
    return profilePicturePath;
  }
}
