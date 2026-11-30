package use_case.saved_movies;

/** Presents saved movie outcomes without depending on a particular view. */
public interface SavedMoviesOutputBoundary {

  /** Presents the active account's updated saved list and selected movie status. */
  void prepareSuccessView(SavedMoviesOutputData outputData);

  /** Presents a validation, session, or persistence failure. */
  void prepareFailView(String errorMessage);
}
