package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerDetection;
import java.util.List;

/** Detection strategy that identifies potential triggers in timestamped caption segments. */
public interface TriggerDetector {

  /**
   * Identifies potential triggers in the segments loaded by the Analyze use case.
   *
   * @param segments timestamped captions to inspect
   * @return potential trigger detections with their source segments
   */
  List<TriggerDetection> detect(List<CaptionSegment> segments);
}
