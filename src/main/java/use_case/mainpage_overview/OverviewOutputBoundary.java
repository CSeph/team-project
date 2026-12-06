package use_case.mainpage_overview;

/** Presentation port for profile contents, loading failures, and navigation. */
public interface OverviewOutputBoundary {

  /**
   * Presents profile contents after all requested values have been loaded.
   *
   * @param outputData profile snapshot prepared by the use case
   */
  void prepareSuccessView(OverviewOutputData outputData);

  /**
   * Presents a profile-loading failure without reporting successful retrieval.
   *
   * @param errorMessage failure explanation prepared by the use case
   */
  void prepareFailView(String errorMessage);

  /** Requests the existing sign-in presentation when no account is active. */
  void prepareNotLoggedInView();

  /** Requests navigation from the profile back to movie search. */
  void switchToSearchView();
}
