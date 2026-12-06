package use_case.analyze;

import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;
import java.util.List;
import java.util.Map;

/** Read-only detection results and warning responses supplied to the Analyze presenter. */
public final class AnalyzeOutputData {

  private final List<TriggerDetection> detections;
  private final Map<TriggerCategory, WarningResponse> warningResponses;

  /**
   * Copies detections and account responses into the analysis result.
   *
   * @param detections time-ordered detections prepared by the use case
   * @param warningResponses responses selected in the account profile
   */
  public AnalyzeOutputData(
      List<TriggerDetection> detections, Map<TriggerCategory, WarningResponse> warningResponses) {
    this.detections = List.copyOf(detections);
    this.warningResponses = Map.copyOf(warningResponses);
  }

  /**
   * Creates analysis results without account-specific response settings.
   *
   * @param detections detections prepared by the use case
   */
  public AnalyzeOutputData(List<TriggerDetection> detections) {
    this(detections, Map.of());
  }

  public List<TriggerDetection> getDetections() {
    return detections;
  }

  /**
   * Looks up the account response accompanying one detected category.
   *
   * @param category category being presented
   * @return stored response, or null when the category has no setting
   */
  public WarningResponse getWarningResponse(TriggerCategory category) {
    return warningResponses.get(category);
  }
}
