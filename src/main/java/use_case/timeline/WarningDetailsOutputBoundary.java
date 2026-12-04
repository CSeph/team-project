package use_case.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/**
 * Output boundary for UC 8 (View Consolidated Trigger Warning Details).
 */
public interface WarningDetailsOutputBoundary {
  /**
   * Presents a consolidated warning together with its contributing individual entries and reviews.
   *
   * @param warning selected consolidated trigger warning
   * @param entries contributing raw trigger warning entries
   */
  void presentDetails(ConsolidatedTriggerWarning warning, List<TriggerWarningEntry> entries);

  /**
   * Presents an error when details for a selected consolidated warning cannot be loaded.
   *
   * @param message error message to display
   */
  void presentError(String message);
}
