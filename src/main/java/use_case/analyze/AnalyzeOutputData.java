package use_case.analyze;

import entity.TriggerDetection;
import java.util.List;

/** An immutable list of trigger detections produced by subtitle analysis. */
public final class AnalyzeOutputData {

  private final List<TriggerDetection> detections;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param detections detected trigger matches
   */
  public AnalyzeOutputData(List<TriggerDetection> detections) {
    this.detections = List.copyOf(detections);
  }

  public List<TriggerDetection> getDetections() {
    return detections;
  }
}
