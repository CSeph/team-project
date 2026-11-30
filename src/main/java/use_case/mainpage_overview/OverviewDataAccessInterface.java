package use_case.mainpage_overview;

import entity.movie.Movie;
import java.util.List;

/** Profile data required by the account overview use case. */
public interface OverviewDataAccessInterface {

  /**
   * Returns the active session username, or null when logged out.
   *
   * @return the active username, or null when logged out
   */
  String getCurrentUsername();

  /**
   * Reads the requested user's saved trigger-preference descriptions.
   *
   * @param username account whose profile is requested
   * @return preference descriptions for this user
   */
  List<String> getTriggerPreferenceSummaries(String username);

  /**
   * Reads the requested user's review descriptions.
   *
   * @param username account whose profile is requested
   * @return review descriptions for this user
   */
  List<String> getReviews(String username);

  /**
   * Reads the requested user's saved movies.
   *
   * @param username account whose profile is requested
   * @return saved movies for this user
   */
  List<Movie> getSavedMovies(String username);
}
