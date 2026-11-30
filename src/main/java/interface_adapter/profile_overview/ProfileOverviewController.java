package interface_adapter.profile_overview;

import use_case.mainpage_overview.OverviewInputBoundary;

/** Starts profile loading and navigation through its application input port. */
public class ProfileOverviewController {

  private final OverviewInputBoundary profileOverviewInteractor;

  /**
   * Connects UI requests to the application input boundary.
   *
   * @param profileOverviewInteractor profile application input boundary
   */
  public ProfileOverviewController(OverviewInputBoundary profileOverviewInteractor) {
    this.profileOverviewInteractor = profileOverviewInteractor;
  }

  /** Starts this application operation through its input boundary. */
  public void execute() {
    profileOverviewInteractor.execute();
  }

  /** Requests navigation back to the movie search view. */
  public void switchToSearchView() {
    profileOverviewInteractor.switchToSearchView();
  }
}
