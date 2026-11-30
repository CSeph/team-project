package interface_adapter.search_movie;

import java.util.ArrayList;
import java.util.List;

/** Stores movie-search display state and notifies interested views. */
public class SearchMovieViewModel {

  public static final String VIEW_NAME = "search movie";

  private final List<SearchMovieViewModelListener> listeners = new ArrayList<>();
  private SearchMovieState state = new SearchMovieState();

  public SearchMovieState getState() {
    return state;
  }

  public void setState(SearchMovieState state) {
    this.state = state;
  }

  /**
   * Registers an observer of subsequent state changes.
   *
   * @param listener observer to register
   */
  public void addListener(SearchMovieViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies observers that display state may have changed. */
  public void notifyStateChanged() {
    for (SearchMovieViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
