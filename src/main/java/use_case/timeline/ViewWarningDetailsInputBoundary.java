package use_case.timeline;

import entity.warning.ConsolidatedTriggerWarning;

/**
 * Input boundary for UC 8 (View Consolidated Trigger Warning Details).
 */
public interface ViewWarningDetailsInputBoundary {
  /**
   * Opens expanded details for one consolidated trigger warning from the timeline.
   *
   * @param warningId consolidated warning identifier
   */
  void openDetails(String warningId);

  /** Opens details for the already loaded timeline event without looking it up again. */
  void openDetails(ConsolidatedTriggerWarning warning);
}
