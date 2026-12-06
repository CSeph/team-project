package interface_adapter.analyze;

import entity.TriggerDetection;
import entity.WarningResponse;
import java.util.ArrayList;
import java.util.List;
import use_case.analyze.AnalyzeOutputBoundary;
import use_case.analyze.AnalyzeOutputData;

/**
 * Formats use-case detections and warning responses into rows for the observable Analyze view
 * model.
 */
public class AnalyzePresenter implements AnalyzeOutputBoundary {

  private final AnalyzeViewModel viewModel;

  /**
   * Connects analyzed detections and failure messages to the model observed by the Analyze view.
   *
   * @param viewModel presentation state updated when the use case returns a result
   */
  public AnalyzePresenter(AnalyzeViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(AnalyzeOutputData outputData) {
    List<DetectionRow> rows = new ArrayList<>();
    for (TriggerDetection d : outputData.getDetections()) {
      rows.add(
          new DetectionRow(
              ConsoleAnalyzePresenter.formatTime(d.getSegment().getStartMillis()),
              ConsoleAnalyzePresenter.formatTime(d.getSegment().getEndMillis()),
              d.getCategory().getDisplayName(),
              d.getSegment().getText(),
              d.getMatchedTerm(),
              Math.round(d.getConfidence() * 100) + "%",
              describe(outputData.getWarningResponse(d.getCategory()))));
    }

    AnalyzeState state = viewModel.getState();
    state.setRows(rows);
    state.setError("");
    if (rows.isEmpty()) {
      state.setMessage("No potential triggers were found.");
    } else {
      state.setMessage(
          rows.size() + " potential trigger(s) found. These are potential, not guaranteed.");
    }
    viewModel.notifyStateChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    AnalyzeState state = viewModel.getState();
    state.setRows(new ArrayList<>());
    state.setMessage("");
    state.setError(errorMessage);
    viewModel.notifyStateChanged();
  }

  static String describe(WarningResponse response) {
    if (response == null) {
      return "Not set";
    }
    switch (response) {
      case SHOW_WARNING:
        return "Show warning";
      case SKIP_CONTENT:
        return "Skip content";
      case MUTE_CONTENT:
        return "Mute content";
      default:
        return response.toString();
    }
  }
}
