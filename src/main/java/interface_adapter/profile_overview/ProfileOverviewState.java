package interface_adapter.profile_overview;

import java.util.ArrayList;
import java.util.List;
import use_case.search_movie.MovieResult;

/**
 * Carries account summaries, saved movies, picture paths, and failures from the presenter to the
 * profile view.
 */
public class ProfileOverviewState {

  private String username = "";
  private List<String> triggerPreferences = new ArrayList<>();
  private List<String> reviews = new ArrayList<>();
  private List<MovieResult> savedMovies = new ArrayList<>();
  private String errorMessage;
  private String profilePicturePath;

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public List<String> getTriggerPreferences() {
    return triggerPreferences;
  }

  public void setTriggerPreferences(List<String> triggerPreferences) {
    this.triggerPreferences = new ArrayList<>(triggerPreferences);
  }

  public List<String> getReviews() {
    return reviews;
  }

  public void setReviews(List<String> reviews) {
    this.reviews = new ArrayList<>(reviews);
  }

  public List<MovieResult> getSavedMovies() {
    return savedMovies;
  }

  public void setSavedMovies(List<MovieResult> savedMovies) {
    this.savedMovies = new ArrayList<>(savedMovies);
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }

  /**
   * Returns where the profile picture is stored.
   *
   * @return the picture's file path, or null when there is none
   */
  public String getProfilePicturePath() {
    return profilePicturePath;
  }

  /**
   * Sets where the profile picture is stored.
   *
   * @param profilePicturePath the picture's file path, or null when there is none
   */
  public void setProfilePicturePath(String profilePicturePath) {
    this.profilePicturePath = profilePicturePath;
  }

  /**
   * Clears the previous account summaries, saved cards, picture, and errors when the session
   * resets.
   */
  public void reset() {
    username = "";
    triggerPreferences = new ArrayList<>();
    reviews = new ArrayList<>();
    savedMovies = new ArrayList<>();
    errorMessage = null;
    profilePicturePath = null;
  }
}
