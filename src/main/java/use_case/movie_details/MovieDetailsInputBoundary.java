package use_case.movie_details;

/** Defines the application operation for loading one selected movie. */
public interface MovieDetailsInputBoundary {
  /**
   * Loads details for the selected movie.
   *
   * @param id provider identity supplied by the selecting caller
   */
  void execute(String id);
}
