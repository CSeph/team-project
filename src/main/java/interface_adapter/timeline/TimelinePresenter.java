package interface_adapter.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.warning.ConsolidatedTriggerWarning;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import use_case.timeline.TimelineOutputBoundary;

/**
 * Presenter for UC 7 that writes formatted timeline updates into {@link TimelineViewModel}.
 */
public class TimelinePresenter implements TimelineOutputBoundary {
  private final TimelineViewModel timelineViewModel;

  /**
   * Creates a timeline presenter bound to the timeline view model.
   *
   * @param timelineViewModel observable timeline state
   */
  public TimelinePresenter(TimelineViewModel timelineViewModel) {
    this.timelineViewModel =
        Objects.requireNonNull(timelineViewModel, "timelineViewModel must not be null");
  }

  @Override
  public void presentTimeline(
      String mediaId,
      List<ConsolidatedTriggerWarning> warnings,
      Set<TriggerCategory> activeCategories,
      SeverityThreshold minSeverity) {
    // TODO(presenter-timeline-1): Populate TimelineState fields (mediaId, warnings,
    //   activeCategories, minSeverity, loading = false, errorMessage = null) and call
    //   timelineViewModel.notifyStateChanged().
    throw new UnsupportedOperationException("TODO: implement TimelinePresenter.presentTimeline");
  }

  @Override
  public void presentError(String message) {
    // TODO(presenter-timeline-2): Clear warnings or preserve previous mediaId, set loading = false,
    //   set errorMessage = message, and notify timelineViewModel.
    throw new UnsupportedOperationException("TODO: implement TimelinePresenter.presentError");
  }
}
