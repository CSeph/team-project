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
    // TODO(presenter-details-1): Populate WarningDetailsState with warning, entries,
    //   errorMessage = null, and call warningDetailsViewModel.notifyStateChanged().
    throw new UnsupportedOperationException(
        "TODO: implement WarningDetailsPresenter.presentDetails");
  }

  @Override
  public void presentError(String message) {
    // TODO(presenter-details-2): Update WarningDetailsState with errorMessage = message and notify
    //   warningDetailsViewModel.
    throw new UnsupportedOperationException("TODO: implement WarningDetailsPresenter.presentError");
  }
}
