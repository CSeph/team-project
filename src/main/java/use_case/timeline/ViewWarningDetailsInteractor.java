package use_case.timeline;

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
    // TODO(uc8-1): Validate warningId (call detailsPresenter.presentError if null/blank).
    //
    // TODO(uc8-2): Fetch consolidated warning via
    //   timelineDataAccess.getConsolidatedWarning(warningId).
    //   If missing, call detailsPresenter.presentError("Consolidated warning not found.") and
    //   return.
    //
    // TODO(uc8-3): Fetch contributing individual entries via
    //   timelineDataAccess.getEntriesByIds(warning.getContributingWarningIds()).
    //
    // TODO(uc8-4): Pass warning and contributing entries to
    //   detailsPresenter.presentDetails(warning, entries).
    throw new UnsupportedOperationException(
        "TODO: implement ViewWarningDetailsInteractor.openDetails");
  }
}
