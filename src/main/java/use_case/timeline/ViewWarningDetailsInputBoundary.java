package use_case.timeline;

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
}
