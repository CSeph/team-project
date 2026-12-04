package data_access.profile;

import entity.movie.Movie;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.mainpage_overview.OverviewDataAccessInterface;
import use_case.mainpage_overview.ProfileDataAccessException;
import use_case.saved_movies.SavedMoviesDataAccessInterface;

/**
 * Adds the persistent movie collection to the existing account-profile provider.
 *
 * <ul>
 *   <li>Input: the unchanged profile provider and the shared saved-movie persistence port.
 *   <li>Action: delegates all existing profile fields and replaces only saved-movie retrieval.
 *   <li>Output: the existing overview interactor receives the active account's real saved movies.
 * </ul>
 *
 * <p>SOLID: OCP extends profile contents without modifying its existing provider. Pattern:
 * Decorator implements the same overview interface and delegates the unchanged operations.
 */
public final class SavedMoviesProfileDataAccessObject implements OverviewDataAccessInterface {
  private final OverviewDataAccessInterface profile;
  private final SavedMoviesDataAccessInterface movies;

  /**
   * Selects the shared collection while keeping the existing profile behavior.
   *
   * <ul>
   *   <li>Input: application-owned profile and saved-movie ports supplied by AppBuilder.
   *   <li>Action: retains both dependencies without reading or writing account files.
   *   <li>Output: the decorator is passed to the existing overview interactor.
   * </ul>
   *
   * <p>SOLID: DIP depends on application ports rather than CSV implementations. Pattern: Decorator.
   *
   * @param profile the existing profile implementation
   * @param movies the application's single shared saved-movie store
   */
  public SavedMoviesProfileDataAccessObject(
      OverviewDataAccessInterface profile, SavedMoviesDataAccessInterface movies) {
    this.profile = Objects.requireNonNull(profile);
    this.movies = Objects.requireNonNull(movies);
  }

  /**
   * Delegates the current session to the existing profile provider.
   *
   * <ul>
   *   <li>Input: the overview interactor's profile-loading request.
   *   <li>Action: reads the current account from the unchanged provider.
   *   <li>Output: the username or logged-out null returns to the interactor.
   * </ul>
   *
   * <p>SOLID: LSP retains the existing session contract. Pattern: Decorator delegation.
   *
   * @return the active username, or null when logged out
   */
  @Override
  public String getCurrentUsername() {
    return profile.getCurrentUsername();
  }

  /**
   * Retains the existing preference-summary behavior.
   *
   * <ul>
   *   <li>Input: the account requested by the overview interactor.
   *   <li>Action: delegates preference-summary retrieval unchanged.
   *   <li>Output: existing summaries return to the overview presentation path.
   * </ul>
   *
   * <p>SOLID: LSP preserves the provider's preference contract. Pattern: Decorator delegation.
   *
   * @param username account requested by the overview use case
   * @return the existing provider's preference summaries
   */
  @Override
  public List<String> getTriggerPreferenceSummaries(String username) {
    return profile.getTriggerPreferenceSummaries(username);
  }

  /**
   * Retains the existing review behavior.
   *
   * <ul>
   *   <li>Input: the account requested by the overview interactor.
   *   <li>Action: delegates review retrieval unchanged.
   *   <li>Output: the existing reviews return to the profile presenter.
   * </ul>
   *
   * <p>SOLID: LSP preserves the provider's review contract. Pattern: Decorator delegation.
   *
   * @param username account requested by the overview use case
   * @return the existing provider's reviews
   */
  /**
   * Forwards the profile picture lookup to the wrapped profile source.
   *
   * @param username the user whose picture is wanted
   * @return the wrapped source's picture path, or null
   */
  @Override
  public String getProfilePicturePath(String username) {
    return profile.getProfilePicturePath(username);
  }

  @Override
  public List<String> getReviews(String username) {
    return profile.getReviews(username);
  }

  /**
   * Supplies the persistent collection instead of the provider's sample saved cards.
   *
   * <ul>
   *   <li>Input: the active account requested by the overview interactor.
   *   <li>Action: reads its saved movies and translates storage failures to the overview contract.
   *   <li>Output: immutable movie snapshots return to the existing profile presentation path.
   * </ul>
   *
   * <p>SOLID: SRP changes only movie retrieval. Pattern: Decorator overrides one operation.
   *
   * <p>Failure handling: missing-item API failures and wrapped IOExceptions are translated to
   * ProfileDataAccessException so the existing overview use case prepares its failure view. Invalid
   * null collections are rejected before the overview attempts to render them.
   *
   * @param username account whose collection is requested
   * @return that account's persistent saved movies
   * @throws ProfileDataAccessException if the collection cannot be read
   */
  @Override
  public List<Movie> getSavedMovies(String username) {
    try {
      final List<Movie> saved = movies.getSavedMovies(username);
      if (saved == null || saved.stream().anyMatch(Objects::isNull)) {
        throw new IllegalStateException("The saved movie collection is invalid.");
      }
      return List.copyOf(saved);
    } catch (MovieDataAccessException
        | IllegalArgumentException
        | IllegalStateException
        | UncheckedIOException exception) {
      System.err.println("===== SAVED MOVIES ERROR =====");
      System.err.println("Username: " + username);
      exception.printStackTrace();
      System.err.println("==============================");
      throw new ProfileDataAccessException("Cannot load saved movies. Please try again.");
    }
  }
}
