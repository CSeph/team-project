package use_case.movie_details;

import entity.movie.Movie;

/** Defines metadata/report retrieval without selecting HTTP or an API implementation. */
public interface MovieDetailsDataAccessInterface {
  /**
   * Retrieves the selected movie and its available source reports.
   *
   * @param id provider identity supplied by the selecting caller
   * @return the selected movie entity and its available source reports
   * @throws use_case.search_movie.MovieNotFoundException if the provider cannot find the movie
   * @throws use_case.mainpage_overview.MovieDataAccessException if movie retrieval fails
   */
  Movie getMovie(String id);
}
