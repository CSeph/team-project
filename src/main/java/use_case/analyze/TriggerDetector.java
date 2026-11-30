package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerDetection;
import java.util.List;

/** Detection strategy that converts caption segments into potential trigger matches. */
public interface TriggerDetector {

  /**
   * Finds potential trigger matches in the supplied captions.
   *
   * @param segments caption segments to inspect
   * @return potential matches found by this strategy
   */
  List<TriggerDetection> detect(List<CaptionSegment> segments);
}
