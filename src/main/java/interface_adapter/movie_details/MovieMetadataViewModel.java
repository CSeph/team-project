package interface_adapter.movie_details;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores selected-movie presentation state and notifies registered callbacks.
 *
 * <ul>
 *   <li>Input: The metadata controller/presenter supplies loading state, a movie, or an error.
 *   <li>Action: Stores selected-movie presentation state and notifies registered callbacks.
 *   <li>Output: The reusable metadata panel rereads this state to render the selection.
 * </ul>
 *
 * <p>SOLID: DIP keeps presentation state independent of Swing components.
 *
 * <p>Pattern: Observer subject.
 */
public final class MovieMetadataViewModel {
  public static final String VIEW_NAME = "movie metadata";
  private final List<Runnable> listeners = new ArrayList<>();
  private Movie movie;
  private String errorMessage;
  private boolean loading;

  /**
   * Registers the callback without coupling this model to a Swing class.
   *
   * <ul>
   *   <li>Input: A composed search or metadata view supplies its observer callback.
   *   <li>Action: Registers the callback without coupling this model to a Swing class.
   *   <li>Output: A later state-change notification invokes that observer.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @param listener observer callback supplied by a composed view
   */
  public void addListener(Runnable listener) {
    listeners.add(listener);
  }

  /**
   * Returns the current selected movie, or null before success without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the current selected movie, or null before
   *       success.
   *   <li>Action: Returns the current selected movie, or null before success without performing
   *       I/O.
   *   <li>Output: The calling presenter, view, or use case receive the current selected movie, or
   *       null before success.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @return current selected movie, or null before success
   */
  public Movie getMovie() {
    return movie;
  }

  /**
   * Returns the current readable error, or null without an error without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the current readable error, or null without
   *       an error.
   *   <li>Action: Returns the current readable error, or null without an error without performing
   *       I/O.
   *   <li>Output: The calling presenter, view, or use case receive the current readable error, or
   *       null without an error.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @return current readable error, or null without an error
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Returns the whether a selected-movie retrieval is pending without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the whether a selected-movie retrieval is
   *       pending.
   *   <li>Action: Returns the whether a selected-movie retrieval is pending without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the whether a selected-movie
   *       retrieval is pending.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @return whether a selected-movie retrieval is pending
   */
  public boolean isLoading() {
    return loading;
  }

  /**
   * Clears old metadata/errors and marks the request as pending.
   *
   * <ul>
   *   <li>Input: The metadata controller starts a newly selected movie request on the UI executor.
   *   <li>Action: Clears old metadata/errors and marks the request as pending.
   *   <li>Output: Observers render loading state without showing stale movie details.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   */
  public void beginLoading() {
    movie = null;
    errorMessage = null;
    loading = true;
    notifyListeners();
  }

  /**
   * Stores that movie and clears loading/error state.
   *
   * <ul>
   *   <li>Input: The metadata presenter supplies the successfully retrieved immutable movie.
   *   <li>Action: Stores that movie and clears loading/error state.
   *   <li>Output: Observers render its metadata and available trigger reports.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @param value value supplied by the calling presenter or copier
   */
  public void showMovie(Movie value) {
    movie = value;
    errorMessage = null;
    loading = false;
    notifyListeners();
  }

  /**
   * Clears old movie details and loading state before storing the error.
   *
   * <ul>
   *   <li>Input: The metadata presenter supplies a readable retrieval failure.
   *   <li>Action: Clears old movie details and loading state before storing the error.
   *   <li>Output: Observers render the failure without retaining another movie selection.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   *
   * @param message readable application failure message
   */
  public void showError(String message) {
    movie = null;
    errorMessage = message;
    loading = false;
    notifyListeners();
  }

  /**
   * Notifies a snapshot of callbacks so subscription changes cannot disrupt this iteration.
   *
   * <ul>
   *   <li>Input: A metadata state mutation finishes changing movie, loading, or error values.
   *   <li>Action: Notifies a snapshot of callbacks so subscription changes cannot disrupt this
   *       iteration.
   *   <li>Output: The metadata panel rereads the view model and refreshes the selection.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of Swing components.
   *
   * <p>Pattern: Observer subject.
   */
  private void notifyListeners() {
    for (Runnable listener : List.copyOf(listeners)) {
      listener.run();
    }
  }
}
