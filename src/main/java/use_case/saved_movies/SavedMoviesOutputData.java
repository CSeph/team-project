package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;

/**
 * Carries an immutable saved-collection presentation snapshot.
 *
 * <ul>
 *   <li>Input: the interactor supplies account identity, selected membership and saved movies.
 *   <li>Action: carries an immutable saved-collection presentation snapshot.
 *   <li>Output: the presenter receives a read-only collection independent of later edits.
 * </ul>
 *
 * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
 * in the Adapter structure.
 */
public final class SavedMoviesOutputData {
  private final String username;
  private final String movieId;
  private final boolean saved;
  private final List<Movie> savedMovies;

  /**
   * Captures one independent collection outcome.
   *
   * <ul>
   *   <li>Input: the interactor supplies account, selected ID, membership and movies.
   *   <li>Action: captures one independent collection outcome.
   *   <li>Output: the immutable snapshot is delivered to its presenter.
   * </ul>
   *
   * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
   * in the Adapter structure.
   *
   * @param username existing account name supplied by the application boundary
   * @param movieId provider identity selected by the view
   * @param saved committed membership of the selected identity
   * @param savedMovies collection snapshots supplied by the interactor
   */
  public SavedMoviesOutputData(
      String username, String movieId, boolean saved, List<Movie> savedMovies) {
    this.username = username;
    this.movieId = movieId;
    this.saved = saved;
    this.savedMovies = List.copyOf(savedMovies);
  }

  /**
   * Returns the account that owns this outcome.
   *
   * <ul>
   *   <li>Input: the presenter reads the username captured by the interactor.
   *   <li>Action: returns the account that owns this outcome.
   *   <li>Output: the account identity controls which profile may be updated.
   * </ul>
   *
   * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
   * in the Adapter structure.
   *
   * @return the account identity controls which profile may be updated
   */
  public String getUsername() {
    return username;
  }

  /**
   * Returns the provider ID whose membership was requested.
   *
   * <ul>
   *   <li>Input: the presenter reads the selected identity captured by the interactor.
   *   <li>Action: returns the provider ID whose membership was requested.
   *   <li>Output: details presentation can reject a superseded selection.
   * </ul>
   *
   * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
   * in the Adapter structure.
   *
   * @return details presentation can reject a superseded selection
   */
  public String getMovieId() {
    return movieId;
  }

  /**
   * Returns the committed membership of the selected movie.
   *
   * <ul>
   *   <li>Input: the presenter reads the interactor membership result.
   *   <li>Action: returns the committed membership of the selected movie.
   *   <li>Output: the details button chooses its Save or Remove label.
   * </ul>
   *
   * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
   * in the Adapter structure.
   *
   * @return the details button chooses its Save or Remove label
   */
  public boolean isSaved() {
    return saved;
  }

  /**
   * Returns the independent read-only collection snapshot.
   *
   * <ul>
   *   <li>Input: the presenter reads movies captured after the storage operation.
   *   <li>Action: returns the independent read-only collection snapshot.
   *   <li>Output: the profile renders only the owning account saved cards.
   * </ul>
   *
   * <p>SOLID: SRP confines this value to transporting one collection outcome. Pattern: Boundary DTO
   * in the Adapter structure.
   *
   * @return the profile renders only the owning account saved cards
   */
  public List<Movie> getSavedMovies() {
    return savedMovies;
  }
}
