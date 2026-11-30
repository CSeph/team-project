package use_case.search_movie;

/** Application input operations for title searching and loading filter choices. */
public interface SearchMovieInputBoundary {

  /**
   * Starts this application operation through its input boundary.
   *
   * @param inputData subtitle-analysis request
   */
  void execute(SearchMovieInputData inputData);

  /** Loads the available search-filter choices through the application input port. */
  void loadFilterOptions();
}
