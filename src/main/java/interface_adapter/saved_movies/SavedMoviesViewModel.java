package interface_adapter.saved_movies;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.saved_movies.SavedMoviesOutputData;

/**
 * Observable saved-movie selection state, independent of Swing and file storage.
 *
 * <ul>
 *   <li>Input: the saved-movie controller and presenter publish request and persistence outcomes.
 *   <li>Action: retains the selected ID, confirmed membership, progress, and user-facing failure.
 *   <li>Output: registered views observe state changes and render their controls.
 * </ul>
 *
 * <p>SOLID: SRP confines this class to presentation state. Pattern: Observer provides notifications
 * without depending on a particular Swing view.
 */
public class SavedMoviesViewModel {
  private final List<Runnable> listeners = new ArrayList<>();
  private String movieId;
  private boolean saved;
  private boolean busy;
  private boolean loaded;
  private String errorMessage;

  /**
   * Creates initially unloaded state for a saved-movie presentation.
   *
   * <ul>
   *   <li>Input: the composition root creates a model before binding views and controllers.
   *   <li>Action: starts without a selection, confirmed membership, or pending operation.
   *   <li>Output: the new state is supplied to the controller, presenter, and observing views.
   * </ul>
   *
   * <p>SOLID: SRP separates state initialization from persistence. Pattern: Observer publisher.
   */
  public SavedMoviesViewModel() {}

  /**
   * Registers a view interested in selection and persistence outcomes.
   *
   * <ul>
   *   <li>Input: an embedding view supplies its refresh callback.
   *   <li>Action: registers the callback without importing Swing or an account implementation.
   *   <li>Output: later state mutations notify that callback on the controller's UI executor.
   * </ul>
   *
   * <p>SOLID: OCP permits additional views without changing this model. Pattern: Observer.
   *
   * @param listener view refresh callback supplied during composition
   */
  public void addListener(Runnable listener) {
    listeners.add(Objects.requireNonNull(listener));
  }

  /**
   * Returns the movie whose membership is being presented.
   *
   * <ul>
   *   <li>Input: a view asks which selection the controller last submitted.
   *   <li>Action: reads the current provider ID without retrieving metadata.
   *   <li>Output: the ID lets the view reject status belonging to another displayed movie.
   * </ul>
   *
   * <p>SOLID: SRP keeps selection state separate from retrieval. Pattern: Observer state accessor.
   *
   * @return selected provider ID, or null before a request
   */
  public String getMovieId() {
    return movieId;
  }

  /**
   * Returns confirmed membership in the active account's collection.
   *
   * <ul>
   *   <li>Input: the view requests the most recent saved-movie outcome.
   *   <li>Action: reads the last confirmed membership flag.
   *   <li>Output: the view selects its Save or Remove button label.
   * </ul>
   *
   * <p>SOLID: SRP keeps display state independent of storage. Pattern: Observer state accessor.
   *
   * @return whether the selected movie is confirmed saved
   */
  public boolean isSaved() {
    return saved;
  }

  /**
   * Returns whether a saved-movie operation is pending.
   *
   * <ul>
   *   <li>Input: the view requests progress after an observer notification.
   *   <li>Action: reads the controller-maintained pending flag.
   *   <li>Output: the view disables repeated mutations until an outcome arrives.
   * </ul>
   *
   * <p>SOLID: SRP limits this accessor to presentation progress. Pattern: Observer state accessor.
   *
   * @return whether a request is still pending
   */
  public boolean isBusy() {
    return busy;
  }

  /**
   * Returns whether membership has been confirmed for this selection.
   *
   * <ul>
   *   <li>Input: the view checks whether the selected movie's status is usable.
   *   <li>Action: distinguishes unknown membership from a confirmed unsaved movie.
   *   <li>Output: the view enables Save or Remove only after a successful lookup.
   * </ul>
   *
   * <p>SOLID: SRP exposes confirmed state without initiating I/O. Pattern: Observer state accessor.
   *
   * @return whether a successful lookup or edit confirmed membership
   */
  public boolean isLoaded() {
    return loaded;
  }

  /**
   * Returns the latest user-facing saved-movie error.
   *
   * <ul>
   *   <li>Input: the view requests a message following an observer notification.
   *   <li>Action: reads the message published by the controller or presenter.
   *   <li>Output: the view renders that message separately from movie-retrieval status.
   * </ul>
   *
   * <p>SOLID: SRP leaves message rendering to the view. Pattern: Observer state accessor.
   *
   * @return error text, or null when no failure is pending
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Starts a membership lookup without displaying a previous account's saved status.
   *
   * <ul>
   *   <li>Input: the UI controller submits a selected ID before scheduling its lookup.
   *   <li>Action: clears confirmed membership and starts pending state for that ID.
   *   <li>Output: observing views disable the selection's Save/Remove control.
   * </ul>
   *
   * <p>SOLID: SRP manages state transitions without accessing accounts. Pattern: Observer.
   *
   * @param id provider identity selected by a movie card
   */
  public void beginLoading(String id) {
    saved = false;
    loaded = false;
    beginUpdate(id);
  }

  /**
   * Starts an edit while retaining confirmed membership for a retry after failure.
   *
   * <ul>
   *   <li>Input: the UI controller submits the ID being saved or removed.
   *   <li>Action: clears stale state for a different ID and marks the operation pending.
   *   <li>Output: observing views immediately disable repeated actions.
   * </ul>
   *
   * <p>SOLID: SRP keeps progress transitions in the state model. Pattern: Observer.
   *
   * @param id provider identity being edited
   */
  public void beginUpdate(String id) {
    if (!Objects.equals(movieId, id)) {
      saved = false;
      loaded = false;
    }
    movieId = id;
    busy = true;
    errorMessage = null;
    notifyListeners();
  }

  /**
   * Publishes confirmed collection membership after a successful application operation.
   *
   * <ul>
   *   <li>Input: the presenter supplies immutable saved-movie output from the use case.
   *   <li>Action: replaces selection and membership, clears failure, and ends pending state.
   *   <li>Output: observing views refresh the selected movie's Save/Remove button.
   * </ul>
   *
   * <p>SOLID: DIP accepts application output without a concrete DAO. Pattern: Observer.
   *
   * @param data successful saved-movie output supplied by the presenter
   */
  public void showSavedMovie(SavedMoviesOutputData data) {
    movieId = data.getMovieId();
    saved = data.isSaved();
    loaded = true;
    busy = false;
    errorMessage = null;
    notifyListeners();
  }

  /**
   * Ends pending state while retaining any previously confirmed membership for retry.
   *
   * <ul>
   *   <li>Input: the presenter or controller supplies an actionable failure explanation.
   *   <li>Action: stores the message and ends progress without inventing a successful edit.
   *   <li>Output: observing views display the failure and may allow a confirmed edit to retry.
   * </ul>
   *
   * <p>SOLID: SRP separates failed state from storage recovery. Pattern: Observer.
   *
   * @param message user-facing failure supplied by the presentation boundary
   */
  public void showError(String message) {
    errorMessage = message;
    busy = false;
    notifyListeners();
  }

  /**
   * Notifies a snapshot of registered observers after a state transition.
   *
   * <ul>
   *   <li>Input: a model transition requests notification on the controller's UI executor.
   *   <li>Action: invokes a copied listener list so registration cannot affect this iteration.
   *   <li>Output: each observing view reads the updated presentation state.
   * </ul>
   *
   * <p>SOLID: OCP supports additional observers without editing transitions. Pattern: Observer.
   */
  private void notifyListeners() {
    for (Runnable listener : List.copyOf(listeners)) {
      listener.run();
    }
  }
}
