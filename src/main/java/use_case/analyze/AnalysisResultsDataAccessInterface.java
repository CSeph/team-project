package use_case.analyze;

import entity.TriggerDetection;
import java.util.List;

/**
 * Remembers the detections from the most recent analysis, so the user can accept or reject them
 * afterwards.
 */
public interface AnalysisResultsDataAccessInterface {

  /**
   * Replaces the latest analysis. Nothing from the previous analysis counts as saved anymore.
   *
   * @param mediaId the movie the subtitles belong to, or null if none was selected
   * @param detections the detections, in the order they are shown
   */
  void saveLatest(String mediaId, List<TriggerDetection> detections);

  /**
   * Returns the latest detections in their displayed result order.
   *
   * @return the detections of the latest analysis, in the order they were shown; empty if none
   */
  List<TriggerDetection> getLatest();

  /**
   * Returns the movie identity associated with the latest analysis.
   *
   * @return the movie the latest analysis was done for, or null if none
   */
  String getLatestMediaId();

  /** Records that the detection at this index was stored as a warning. */
  void markSaved(int index);

  /**
   * Reports whether a detection has already been persisted as a warning.
   *
   * @return whether the detection at this index was already stored as a warning
   */
  boolean isSaved(int index);

  /**
   * Returns the warning identity previously reserved for a detection.
   *
   * @return the warning ID already chosen for the detection at this index, or null if none yet
   */
  String getWarningId(int index);

  /** Remembers the warning ID chosen for this detection, so retries reuse it. */
  void setWarningId(int index, String warningId);
}
