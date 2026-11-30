package use_case.search_movie.filter;

import entity.movie.Movie;

/** Interchangeable strategy for deciding whether a movie passes a search filter. */
public interface MovieFilter {

  /**
   * Determines whether the supplied movie passes this filter strategy.
   *
   * @param movie movie result to display
   * @return whether the movie satisfies this filter
   */
  boolean matches(Movie movie);
}
