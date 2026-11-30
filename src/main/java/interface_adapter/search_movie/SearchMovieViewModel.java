package interface_adapter.search_movie;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the current state and notifies views when it changes.
 *
 * <ul>
 *   <li>Input: The presenter or controller supplies search display state and registered listeners.
 *   <li>Action: Stores the current state and notifies views when it changes.
 *   <li>Output: Observer callbacks tell the search view to read and render the updated state.
 * </ul>
 *
 * <p>SOLID: DIP keeps presentation state independent of a concrete Swing view.
 *
 * <p>Pattern: Observer subject.
 */
public class SearchMovieViewModel {

  public static final String VIEW_NAME = "search movie";

  private final List<SearchMovieViewModelListener> listeners = new ArrayList<>();
  private SearchMovieState state = new SearchMovieState();

  /**
   * Returns the current search presentation state without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the current search presentation state.
   *   <li>Action: Returns the current search presentation state without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the current search presentation
   *       state.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of a concrete Swing view.
   *
   * <p>Pattern: Observer subject.
   *
   * @return current search presentation state
   */
  public SearchMovieState getState() {
    return state;
  }

  /**
   * Stores the supplied current search presentation state for the current presentation.
   *
   * <ul>
   *   <li>Input: The search presenter or UI adapter supplies the current search presentation state.
   *   <li>Action: Stores the supplied current search presentation state for the current
   *       presentation.
   *   <li>Output: The view model exposes the new value on the next observer notification.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of a concrete Swing view.
   *
   * <p>Pattern: Observer subject.
   *
   * @param state search state supplied by a presenter or UI adapter
   */
  public void setState(SearchMovieState state) {
    this.state = state;
  }

  /**
   * Registers the callback without coupling this model to a Swing class.
   *
   * <ul>
   *   <li>Input: A composed search or metadata view supplies its observer callback.
   *   <li>Action: Registers the callback without coupling this model to a Swing class.
   *   <li>Output: A later state-change notification invokes that observer.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of a concrete Swing view.
   *
   * <p>Pattern: Observer subject.
   *
   * @param listener observer callback supplied by a composed view
   */
  public void addListener(SearchMovieViewModelListener listener) {
    listeners.add(listener);
  }

  /**
   * Calls every registered search observer.
   *
   * <ul>
   *   <li>Input: The search presenter finishes updating the current display state.
   *   <li>Action: Calls every registered search observer.
   *   <li>Output: Search views reread the view model and repaint results, choices, or errors.
   * </ul>
   *
   * <p>SOLID: DIP keeps presentation state independent of a concrete Swing view.
   *
   * <p>Pattern: Observer subject.
   */
  public void notifyStateChanged() {
    for (SearchMovieViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
