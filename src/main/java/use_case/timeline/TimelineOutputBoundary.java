package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.warning.ConsolidatedTriggerWarning;
import java.util.List;
import java.util.Set;

/**
 * Output boundary for UC 7 (View Consolidated Trigger Timeline).
 */
public interface TimelineOutputBoundary {
  /**
   * Presents the filtered consolidated warnings and active filter state.
   *
   * @param mediaId target media identifier
   * @param warnings matching consolidated warnings to display
   * @param activeCategories currently active trigger category filter set
   * @param minSeverity minimum severity threshold filter, or {@code null} when unfiltered
   */
  void presentTimeline(
      String mediaId,
      List<ConsolidatedTriggerWarning> warnings,
      Set<TriggerCategory> activeCategories,
      SeverityThreshold minSeverity);

  /** Presents filtered warnings alongside the unfiltered totals for this movie. */
  default void presentTimeline(
      String mediaId,
      List<ConsolidatedTriggerWarning> warnings,
      Set<TriggerCategory> activeCategories,
      SeverityThreshold minSeverity,
      int totalWarningCount,
      int totalWarningTypeCount) {
    presentTimeline(mediaId, warnings, activeCategories, minSeverity);
  }

  /**
   * Presents a user-readable timeline loading or filtering error.
   *
   * @param message error message to display
   */
  void presentError(String message);
}
