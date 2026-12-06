package interface_adapter.analyze;

import java.util.ArrayList;
import java.util.List;

/** Holds presenter-supplied analysis state and notifies observers that refresh the Analyze view. */
public class AnalyzeViewModel {

  public static final String VIEW_NAME = "analyze subtitles";

  private final List<AnalyzeViewModelListener> listeners = new ArrayList<>();
  private AnalyzeState state = new AnalyzeState();

  public AnalyzeState getState() {
    return state;
  }

  public void setState(AnalyzeState state) {
    this.state = state;
  }

  /**
   * Registers an observer that refreshes the subtitle-analysis view from presenter-supplied state.
   *
   * @param listener observer of subtitle-analysis presentation changes
   */
  public void addListener(AnalyzeViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered subtitle-analysis observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (AnalyzeViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
