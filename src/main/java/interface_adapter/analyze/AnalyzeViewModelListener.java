package interface_adapter.analyze;

/** Receives analysis-state notifications so a registered view can refresh its displayed results. */
public interface AnalyzeViewModelListener {

  /** Requests a view refresh after the Analyze presenter changes the model state. */
  void stateChanged();
}
