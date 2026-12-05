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

    final TimelineState state = timelineViewModel.getState();

    state.setMediaId(mediaId);
    state.setWarnings(List.copyOf(warnings));
    state.setActiveCategories(Set.copyOf(activeCategories));
    state.setMinSeverity(minSeverity);
    state.setLoading(false);
    state.setErrorMessage(null);

    timelineViewModel.notifyStateChanged();
  }

  @Override
  public void presentError(String message) {
    final TimelineState state = timelineViewModel.getState();

    state.setWarnings(List.of());
    state.setLoading(false);
    state.setErrorMessage(message);

    timelineViewModel.notifyStateChanged();
  }
}
