package interface_adapter.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import java.util.Objects;
import java.util.Set;
import use_case.timeline.ViewTimelineInputBoundary;

/**
 * Controller mediating user timeline actions into UC 7 interactor calls.
 */
public class TimelineController {
  private final ViewTimelineInputBoundary viewTimelineInteractor;

  /**
   * Creates a timeline controller bound to the UC 7 input boundary.
   *
   * @param viewTimelineInteractor UC 7 input port
   */
  public TimelineController(ViewTimelineInputBoundary viewTimelineInteractor) {
    this.viewTimelineInteractor =
        Objects.requireNonNull(viewTimelineInteractor, "viewTimelineInteractor must not be null");
  }

  /**
   * Requests loading the consolidated timeline for a selected media item.
   *
   * @param mediaId selected media identifier
   * @param username current logged-in username, or {@code null}
   */
  public void loadTimeline(String mediaId, String username) {
    viewTimelineInteractor.loadTimeline(mediaId, username);
  }

  /**
   * Requests re-filtering the current media item's consolidated timeline.
   *
   * @param mediaId selected media identifier
   * @param categories selected categories ({@code null} for all; empty to show none)
   * @param minSeverity minimum severity threshold, or {@code null} for any severity
   */
  public void applyFilter(
      String mediaId, Set<TriggerCategory> categories, SeverityThreshold minSeverity) {
    viewTimelineInteractor.applyFilter(mediaId, categories, minSeverity);
  }
}
