package use_case.mainpage_overview;

/** Application operations available to the profile overview controller. */
public interface OverviewInputBoundary {

  /** Starts this application operation through its input boundary. */
  void execute();

  /** Requests navigation back to the movie search view. */
  void switchToSearchView();
}
