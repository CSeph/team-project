package interface_adapter.profile_overview;

import use_case.mainpage_overview.OverviewInputBoundary;

/**
 * Forwards profile and search-navigation actions from the view through the overview input boundary.
 */
public class ProfileOverviewController {

  private final OverviewInputBoundary profileOverviewInteractor;

  /**
   * Connects profile-view actions to the overview use case supplied by application composition.
   *
   * @param profileOverviewInteractor input boundary that loads the current profile or returns to
   *     search
   */
  public ProfileOverviewController(OverviewInputBoundary profileOverviewInteractor) {
    this.profileOverviewInteractor = profileOverviewInteractor;
  }

  /**
   * Forwards the profile-view request to the overview use case so its presenter can refresh the
   * view.
   */
  public void execute() {
    profileOverviewInteractor.execute();
  }

  /** Forwards the profile view's Back action to the overview use case for search navigation. */
  public void switchToSearchView() {
    profileOverviewInteractor.switchToSearchView();
  }
}
