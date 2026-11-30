package use_case.search_movie;

import entity.movie.Movie;
import java.util.List;

/** Movie title searches and available genres required by the search application. */
public interface SearchMovieDataAccessInterface {

  /**
   * Finds movies whose titles match the supplied query.
   *
   * @param query movie title supplied by the caller
   * @return matching movies; an empty list is also accepted as a not-found result
   * @throws MovieNotFoundException when the provider reports no matching movies as a failure
   * @throws use_case.mainpage_overview.MovieDataAccessException when retrieval fails
   */
  List<Movie> searchByTitle(String query);

  /**
   * Returns the genre choices currently available from this provider.
   *
   * @return available genre labels
   */
  List<String> getAvailableGenres();
}
