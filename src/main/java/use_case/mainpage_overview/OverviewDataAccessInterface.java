package use_case.mainpage_overview;

import entity.movie.Movie;
import java.util.List;

/** Read port for the current account and the contents displayed on its profile overview. */
public interface OverviewDataAccessInterface {

  /**
   * Returns the account identity currently supplied by session storage.
   *
   * @return current username, or null when no account is signed in
   */
  String getCurrentUsername();

  /**
   * Loads readable trigger selections for the profile use case.
   *
   * @param username account whose preferences are requested
   * @return preference descriptions to display
   */
  List<String> getTriggerPreferenceSummaries(String username);

  /**
   * Loads the available review descriptions for the profile use case.
   *
   * @param username account whose reviews are requested
   * @return review descriptions to display
   */
  List<String> getReviews(String username);

  /**
   * Loads movies belonging to the requested profile account.
   *
   * @param username account whose saved collection is requested
   * @return saved movie metadata for conversion to presentation results
   */
  List<Movie> getSavedMovies(String username);

  /**
   * Returns where the user's profile picture is stored.
   *
   * <p>This is a default method so existing implementations keep compiling (OCP). A wrapper
   * (decorator) around another implementation must override it and forward the call, otherwise this
   * default hides the wrapped picture.
   *
   * @param username the user whose picture is wanted
   * @return the picture's file path, or null when the user has no picture
   */
  default String getProfilePicturePath(String username) {
    return null;
  }
}
