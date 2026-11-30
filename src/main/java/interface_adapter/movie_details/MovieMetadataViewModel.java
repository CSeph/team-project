package interface_adapter.movie_details;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;

/**
 * Observable movie presentation state; mutations are dispatched by the controller's UI executor.
 */
public final class MovieMetadataViewModel {
  public static final String VIEW_NAME = "movie metadata";
  private final List<Runnable> listeners = new ArrayList<>();
  private Movie movie;
  private String errorMessage;
  private boolean loading;

  /** Registers a view without depending on Swing. */
  public void addListener(Runnable listener) {
    listeners.add(listener);
  }

  /** Returns the current immutable movie, or null before a successful load. */
  public Movie getMovie() {
    return movie;
  }

  /** Returns an actionable failure, or null when loading/successful. */
  public String getErrorMessage() {
    return errorMessage;
  }

  /** Returns whether a selected-movie request is pending. */
  public boolean isLoading() {
    return loading;
  }

  /** Clears stale details when a new selection starts. */
  public void beginLoading() {
    movie = null;
    errorMessage = null;
    loading = true;
    notifyListeners();
  }

  /** Replaces presentation state after successful retrieval. */
  public void showMovie(Movie value) {
    movie = value;
    errorMessage = null;
    loading = false;
    notifyListeners();
  }

  /** Clears prior details after a failed retrieval. */
  public void showError(String message) {
    movie = null;
    errorMessage = message;
    loading = false;
    notifyListeners();
  }

  private void notifyListeners() {
    for (Runnable listener : List.copyOf(listeners)) {
      listener.run();
    }
  }
}
