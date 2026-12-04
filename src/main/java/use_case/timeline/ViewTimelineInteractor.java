package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import java.util.Objects;
import java.util.Set;
import use_case.account.TriggerPreferencesDataAccessInterface;

/**
 * Interactor for UC 7 (View Consolidated Trigger Timeline).
 */
public class ViewTimelineInteractor implements ViewTimelineInputBoundary {
  private final TimelineDataAccess timelineDataAccess;
  private final TriggerPreferencesDataAccessInterface preferencesDataAccess;
  private final WarningConsolidator warningConsolidator;
  private final TimelineOutputBoundary timelinePresenter;

  /**
   * Creates the timeline interactor with its required persistence, consolidation, and output ports.
   *
   * @param timelineDataAccess data access port for stored timelines and raw warnings
   * @param preferencesDataAccess data access port for user saved trigger preferences
   * @param warningConsolidator consolidation algorithm strategy
   * @param timelinePresenter output port updating the timeline view model
   */
  public ViewTimelineInteractor(
      TimelineDataAccess timelineDataAccess,
      TriggerPreferencesDataAccessInterface preferencesDataAccess,
      WarningConsolidator warningConsolidator,
      TimelineOutputBoundary timelinePresenter) {
    this.timelineDataAccess =
        Objects.requireNonNull(timelineDataAccess, "timelineDataAccess must not be null");
    this.preferencesDataAccess =
        Objects.requireNonNull(preferencesDataAccess, "preferencesDataAccess must not be null");
    this.warningConsolidator =
        Objects.requireNonNull(warningConsolidator, "warningConsolidator must not be null");
    this.timelinePresenter =
        Objects.requireNonNull(timelinePresenter, "timelinePresenter must not be null");
  }

  @Override
  public void loadTimeline(String mediaId, String username) {
    // TODO(uc7-load-1): Validate mediaId (presentError if null/blank).
    //
    // TODO(uc7-load-2): Read stored state:
    //   MediaTimelineState state = timelineDataAccess.getTimeline(mediaId);
    //
    // TODO(uc7-load-3): If state == null || state.isOutOfDate():
    //   - Fetch raw entries via timelineDataAccess.getRawWarnings(mediaId).
    //   - Consolidate via warningConsolidator.consolidate(entries).
    //   - Persist new timeline via timelineDataAccess.saveTimeline(mediaId, consolidated).
    //   - Use consolidated list as the base warnings; otherwise use state.getWarnings().
    //
    // TODO(uc7-load-4): Resolve initial filter from preferencesDataAccess.getPreferences(username)
    //   (gracefully fall back to empty category filter if username is null or lookup fails):
    //   - Collect selected TriggerPreference entries (pref.isSelected()).
    //   - Filter warnings: include warnings whose category is selected AND whose severity.ordinal()
    //     >= matching preference's getSeverityThreshold().ordinal().
    //   - Pass matching warnings and active filter state to timelinePresenter.presentTimeline(...).
    throw new UnsupportedOperationException("TODO: implement ViewTimelineInteractor.loadTimeline");
  }

  @Override
  public void applyFilter(
      String mediaId, Set<TriggerCategory> categories, SeverityThreshold minSeverity) {
    // TODO(uc7-filter-1): Validate mediaId (presentError if null/blank).
    //
    // TODO(uc7-filter-2): Read consolidated timeline (from timelineDataAccess.getTimeline(mediaId),
    //   or consolidate & save if missing/out of date just like loadTimeline).
    //
    // TODO(uc7-filter-3): Filter warnings against provided categories (empty => all categories) and
    //   minSeverity (null => any severity, else warning.getSeverity().ordinal() >= minSeverity).
    //
    // TODO(uc7-filter-4): Call timelinePresenter.presentTimeline(mediaId, filtered, categories,
    //   minSeverity).
    throw new UnsupportedOperationException("TODO: implement ViewTimelineInteractor.applyFilter");
  }
}
