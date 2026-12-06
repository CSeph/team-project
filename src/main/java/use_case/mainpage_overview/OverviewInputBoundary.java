package use_case.mainpage_overview;

/** Input port for loading the current account profile and returning to movie search. */
public interface OverviewInputBoundary {

  /** Loads the active account profile and sends its contents to the output boundary. */
  void execute();

  /** Returns profile navigation to the existing movie search view. */
  void switchToSearchView();
}
