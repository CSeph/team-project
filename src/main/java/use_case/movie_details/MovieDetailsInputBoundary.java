package use_case.movie_details;

/** Input port for selecting a movie by the identity returned by search. */
public interface MovieDetailsInputBoundary {
  /** Requests movie metadata and available community reports. */
  void execute(String id);
}
