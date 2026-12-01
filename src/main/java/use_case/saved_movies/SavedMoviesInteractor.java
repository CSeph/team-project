package use_case.saved_movies;

import entity.movie.Movie;
import java.util.List;
import java.util.Objects;

/**
 * Coordinates saved-movie membership and edits for the active account.
 *
 * <ul>
 *   <li>Input: the input boundary receives a selection or edit from a UI controller.
 *   <li>Action: coordinates saved-movie membership and edits for the active account.
 *   <li>Output: the output boundary receives committed membership or a safe failure.
 * </ul>
 *
 * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
 * coordinator using Adapter ports.
 */
public class SavedMoviesInteractor implements SavedMoviesInputBoundary {
  public static final String NOT_LOGGED_IN_MESSAGE = "Please log in to manage saved movies.";
  public static final String INVALID_MOVIE_MESSAGE = "Please select a movie first.";
  public static final String SESSION_CHANGED_MESSAGE =
      "Your account session changed. Please reopen the movie.";
  public static final String STORAGE_FAILED_MESSAGE =
      "Your saved movies could not be loaded or updated. Please try again.";

  private final SavedMoviesDataAccessInterface savedMoviesDataAccess;
  private final SavedMoviesOutputBoundary presenter;

  /**
   * Connects collection rules to persistence and presentation.
   *
   * <ul>
   *   <li>Input: composition supplies saved-movie and output boundaries.
   *   <li>Action: connects collection rules to persistence and presentation.
   *   <li>Output: controller calls operate through the supplied application ports.
   * </ul>
   *
   * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
   * coordinator using Adapter ports.
   *
   * @param savedMoviesDataAccess application persistence and session boundary
   * @param presenter application output boundary updated after an operation
   */
  public SavedMoviesInteractor(
      SavedMoviesDataAccessInterface savedMoviesDataAccess, SavedMoviesOutputBoundary presenter) {
    this.savedMoviesDataAccess = Objects.requireNonNull(savedMoviesDataAccess);
    this.presenter = Objects.requireNonNull(presenter);
  }

  /**
   * Loads membership without adding or removing a movie.
   *
   * <ul>
   *   <li>Input: the controller supplies the captured account and currently selected movie ID.
   *   <li>Action: loads membership without adding or removing a movie.
   *   <li>Output: the output boundary receives membership and collection state.
   * </ul>
   *
   * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
   * coordinator using Adapter ports.
   *
   * @param username account captured when the selection was submitted
   * @param movieId provider identity selected by the view
   */
  @Override
  public void load(String username, String movieId) {
    execute(username, movieId, () -> {});
  }

  /**
   * Saves the displayed movie using its already-loaded metadata.
   *
   * <ul>
   *   <li>Input: the controller supplies the account captured at Save and its immutable movie.
   *   <li>Action: validates the session and always writes using that captured account.
   *   <li>Output: the output boundary receives committed membership after persistence.
   * </ul>
   *
   * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
   * coordinator using Adapter ports.
   *
   * @param username account captured when Save was clicked
   * @param movie already-loaded movie supplied by the input boundary
   */
  @Override
  public void save(String username, Movie movie) {
    execute(
        username,
        movie == null ? null : movie.getId(),
        () -> savedMoviesDataAccess.saveMovie(username, movie));
  }

  /**
   * Removes the selected movie without duplicating application logic.
   *
   * <ul>
   *   <li>Input: a details or profile controller supplies its captured account and provider ID.
   *   <li>Action: removes the selected movie without duplicating application logic.
   *   <li>Output: the output boundary receives the remaining saved collection.
   * </ul>
   *
   * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
   * coordinator using Adapter ports.
   *
   * @param username account captured when Remove was clicked
   * @param movieId provider identity selected by the view
   */
  @Override
  public void remove(String username, String movieId) {
    execute(username, movieId, () -> savedMoviesDataAccess.removeMovie(username, movieId));
  }

  /**
   * Validates the active session before a collection operation.
   *
   * <ul>
   *   <li>Input: an input method supplies the captured account, selected ID, and mutation.
   *   <li>Action: rejects a changed session and keeps the captured owner even during a later
   *       switch.
   *   <li>Output: the presenter receives a committed snapshot or safe failure.
   * </ul>
   *
   * <p>SOLID: SRP groups only operations on the active account saved collection. Pattern: Use-case
   * coordinator using Adapter ports.
   *
   * @param username immutable request owner captured by the controller, not a fresh session lookup
   * @param movieId provider identity selected by the view
   * @param mutation validated collection operation selected by the input method
   */
  private void execute(String username, String movieId, Runnable mutation) {
    final SavedMoviesOutputData outputData;
    try {
      final String activeUsername = savedMoviesDataAccess.getCurrentUsername();
      if (username == null
          || username.isBlank()
          || activeUsername == null
          || activeUsername.isBlank()) {
        presenter.prepareFailView(NOT_LOGGED_IN_MESSAGE);
        return;
      }
      if (!username.equals(activeUsername)) {
        presenter.prepareFailView(SESSION_CHANGED_MESSAGE);
        return;
      }
      if (movieId == null || movieId.isBlank()) {
        presenter.prepareFailView(INVALID_MOVIE_MESSAGE);
        return;
      }
      mutation.run();
      final List<Movie> movies = savedMoviesDataAccess.getSavedMovies(username);
      final boolean saved = movies.stream().anyMatch(movie -> movieId.equals(movie.getId()));
      outputData = new SavedMoviesOutputData(username, movieId, saved, movies);
    } catch (IllegalArgumentException | IllegalStateException exception) {
      presenter.prepareFailView(STORAGE_FAILED_MESSAGE);
      return;
    }
    presenter.prepareSuccessView(outputData);
  }
}
