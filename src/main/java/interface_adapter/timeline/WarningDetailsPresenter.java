package interface_adapter.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import java.util.Objects;
import use_case.timeline.WarningDetailsOutputBoundary;

/**
 * Presenter for UC 8 updating {@link WarningDetailsViewModel}.
 */
public class WarningDetailsPresenter implements WarningDetailsOutputBoundary {
  private final WarningDetailsViewModel warningDetailsViewModel;

  /**
   * Creates a warning details presenter bound to its view model.
   *
   * @param warningDetailsViewModel observable details state
   */
  public WarningDetailsPresenter(WarningDetailsViewModel warningDetailsViewModel) {
    this.warningDetailsViewModel =
        Objects.requireNonNull(
            warningDetailsViewModel, "warningDetailsViewModel must not be null");
  }

  @Override
  public void presentDetails(
      ConsolidatedTriggerWarning warning, List<TriggerWarningEntry> entries) {

    final WarningDetailsState state = warningDetailsViewModel.getState();
    state.setWarning(warning);
    state.setContributingEntries(List.copyOf(entries));
    state.setErrorMessage(null);
    state.setLoading(false);

    warningDetailsViewModel.notifyStateChanged();
  }

  @Override
  public void presentError(String message) {
    final WarningDetailsState state = warningDetailsViewModel.getState();
    state.setWarning(null);
    state.setContributingEntries(List.of());
    state.setErrorMessage(message);
    state.setLoading(false);
    warningDetailsViewModel.notifyStateChanged();
  }
}
