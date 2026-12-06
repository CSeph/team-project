package use_case.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import java.util.Objects;

/**
 * Interactor for UC 8 (View Consolidated Trigger Warning Details).
 */
public class ViewWarningDetailsInteractor implements ViewWarningDetailsInputBoundary {
  private final TimelineDataAccess timelineDataAccess;
  private final WarningDetailsOutputBoundary detailsPresenter;

  /**
   * Creates the warning details interactor with its persistence and output ports.
   *
   * @param timelineDataAccess data access port for reading consolidated warnings and raw entries
   * @param detailsPresenter output port updating the warning details view model
   */
  public ViewWarningDetailsInteractor(
      TimelineDataAccess timelineDataAccess, WarningDetailsOutputBoundary detailsPresenter) {
    this.timelineDataAccess =
        Objects.requireNonNull(timelineDataAccess, "timelineDataAccess must not be null");
    this.detailsPresenter =
        Objects.requireNonNull(detailsPresenter, "detailsPresenter must not be null");
  }

  @Override
  public void openDetails(String warningId) {
    if (warningId == null || warningId.isBlank()) {
      detailsPresenter.presentError("Select a consolidated warning to view its details.");
      return;
    }

    try {
      final ConsolidatedTriggerWarning warning =
          timelineDataAccess.getConsolidatedWarning(warningId);
      if (warning == null) {
        detailsPresenter.presentError("Consolidated warning not found.");
        return;
      }
      final List<TriggerWarningEntry> entries =
          timelineDataAccess.getEntriesByIds(
              warning.getMediaId(), warning.getContributingWarningIds());
      detailsPresenter.presentDetails(warning, entries == null ? List.of() : entries);
    } catch (RuntimeException exception) {
      detailsPresenter.presentError("The warning details could not be loaded.");
    }
  }

  @Override
  public void openDetails(ConsolidatedTriggerWarning warning) {
    if (warning == null) {
      detailsPresenter.presentError("Select a consolidated warning to view its details.");
      return;
    }
    try {
      final List<TriggerWarningEntry> entries =
          timelineDataAccess.getEntriesByIds(
              warning.getMediaId(), warning.getContributingWarningIds());
      detailsPresenter.presentDetails(warning, entries == null ? List.of() : entries);
    } catch (RuntimeException exception) {
      detailsPresenter.presentError("The submitted reports could not be loaded. Please try again.");
    }
  }
}
