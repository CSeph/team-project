package use_case.saved_movies;

/** Defines presentation of saved-collection outcomes. */
public interface SavedMoviesOutputBoundary {

  /**
   * @param outputData committed collection outcome supplied by the interactor
   */
  void prepareSuccessView(SavedMoviesOutputData outputData);

  /**
   * @param errorMessage safe failure explanation supplied by the interactor
   */
  void prepareFailView(String errorMessage);
}
