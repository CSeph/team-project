package interface_adapter.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import java.util.Objects;
import use_case.timeline.ViewWarningDetailsInputBoundary;

/**
 * Controller forwarding consolidated warning selection into UC 8.
 */
public class WarningDetailsController {
  private final ViewWarningDetailsInputBoundary viewWarningDetailsInteractor;

  /**
   * Creates a warning details controller bound to the UC 8 input boundary.
   *
   * @param viewWarningDetailsInteractor UC 8 input port
   */
  public WarningDetailsController(ViewWarningDetailsInputBoundary viewWarningDetailsInteractor) {
    this.viewWarningDetailsInteractor =
        Objects.requireNonNull(
            viewWarningDetailsInteractor, "viewWarningDetailsInteractor must not be null");
  }

  /**
   * Opens expanded details for the selected consolidated warning identifier.
   *
   * @param warningId consolidated warning identifier
   */
  public void openDetails(String warningId) {
    viewWarningDetailsInteractor.openDetails(warningId);
  }

  /** Opens details for a timeline event already loaded in the movie page. */
  public void openDetails(ConsolidatedTriggerWarning warning) {
    viewWarningDetailsInteractor.openDetails(warning);
  }
}
