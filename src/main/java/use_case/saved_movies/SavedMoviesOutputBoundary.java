package use_case.saved_movies;

/** Defines presentation of saved-collection outcomes. */
public interface SavedMoviesOutputBoundary {

  /**
   * Presents a successful saved-collection outcome.
   *
   * @param outputData committed collection outcome supplied by the interactor
   */
  void prepareSuccessView(SavedMoviesOutputData outputData);

  /**
   * Presents an explanation of a failed saved-collection operation.
   *
   * @param errorMessage safe failure explanation supplied by the interactor
   */
  void prepareFailView(String errorMessage);
}
