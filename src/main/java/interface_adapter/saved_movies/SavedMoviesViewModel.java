package interface_adapter.saved_movies;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.saved_movies.SavedMoviesOutputData;

/** Observable saved-movie selection state, independent of Swing and file storage. */
public class SavedMoviesViewModel {
  private final List<Runnable> listeners = new ArrayList<>();
  private String movieId;
  private boolean saved;
  private boolean busy;
  private boolean loaded;
  private String errorMessage;

  /** Registers a view interested in selection and persistence outcomes. */
  public void addListener(Runnable listener) {
    listeners.add(Objects.requireNonNull(listener));
  }

  public String getMovieId() {
    return movieId;
  }

  public boolean isSaved() {
    return saved;
  }

  public boolean isBusy() {
    return busy;
  }

  public boolean isLoaded() {
    return loaded;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  /** Starts a membership lookup without displaying a previous account's saved status. */
  public void beginLoading(String id) {
    saved = false;
    loaded = false;
    beginUpdate(id);
  }

  /** Disables duplicate mutations while retaining the last confirmed membership for retries. */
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

  /** Publishes the committed collection's membership for the selected movie. */
  public void showSavedMovie(SavedMoviesOutputData data) {
    movieId = data.getMovieId();
    saved = data.isSaved();
    loaded = true;
    busy = false;
    errorMessage = null;
    notifyListeners();
  }

  /** Retains the last confirmed membership so a failed mutation can be retried. */
  public void showError(String message) {
    errorMessage = message;
    busy = false;
    notifyListeners();
  }

  private void notifyListeners() {
    for (Runnable listener : List.copyOf(listeners)) {
      listener.run();
    }
  }
}
