package use_case.mainpage_overview;

/** Presentation and navigation outcomes of the profile overview use case. */
public interface OverviewOutputBoundary {

  /**
   * Presents a successful application result.
   *
   * @param outputData successful application result
   */
  void prepareSuccessView(OverviewOutputData outputData);

  /**
   * Presents an application failure.
   *
   * @param errorMessage failure message to display
   */
  void prepareFailView(String errorMessage);

  /** Presents the outcome for a request without an active account. */
  void prepareNotLoggedInView();

  /** Requests navigation back to the movie search view. */
  void switchToSearchView();
}
