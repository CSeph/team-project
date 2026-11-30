package interface_adapter.search_movie;

/** Observer notified when movie-search display state changes. */
public interface SearchMovieViewModelListener {

  /** Handles a notification that display state may have changed. */
  void stateChanged();
}
