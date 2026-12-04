package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import java.util.Set;

/**
 * Input boundary for UC 7 (View Consolidated Trigger Timeline).
 */
public interface ViewTimelineInputBoundary {
  /**
   * Loads the consolidated timeline for a media item using the user's saved preferences as the
   * initial filter, recomputing and persisting the timeline if missing or out of date.
   *
   * @param mediaId target media identifier
   * @param username current logged-in username, or {@code null} when unauthenticated
   */
  void loadTimeline(String mediaId, String username);

  /**
   * Updates the active category and severity filters on the selected media item's timeline.
   *
   * @param mediaId target media identifier
   * @param categories selected categories to include (empty set shows all categories)
   * @param minSeverity minimum severity threshold, or {@code null} to include all severities
   */
  void applyFilter(
      String mediaId, Set<TriggerCategory> categories, SeverityThreshold minSeverity);
}
