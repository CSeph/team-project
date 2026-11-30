package interface_adapter.search_movie;

/**
 * Defines the callback implemented by interested search views.
 *
 * <ul>
 *   <li>Input: The search view model emits a notification after a presentation update.
 *   <li>Action: Defines the callback implemented by interested search views.
 *   <li>Output: The implementing view rereads the model and refreshes its controls and movie cards.
 * </ul>
 *
 * <p>SOLID: DIP lets the view model notify an interface instead of a Swing component.
 *
 * <p>Pattern: Observer callback interface.
 */
public interface SearchMovieViewModelListener {

  /**
   * Signals the implementing view to reread the latest presentation state.
   *
   * <ul>
   *   <li>Input: The search view model emits a state-change notification.
   *   <li>Action: Signals the implementing view to reread the latest presentation state.
   *   <li>Output: That view refreshes its search controls and movie cards.
   * </ul>
   *
   * <p>SOLID: DIP lets the view model notify an interface instead of a Swing component.
   *
   * <p>Pattern: Observer callback interface.
   */
  void stateChanged();
}
