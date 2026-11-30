package use_case.search_movie;

import use_case.mainpage_overview.MovieDataAccessException;

/** Distinguishes a valid empty search or absent movie from a service failure. */
public final class MovieNotFoundException extends MovieDataAccessException {
  private static final long serialVersionUID = 1L;

  /** Supplies the agreed error code for a movie that cannot be found. */
  public MovieNotFoundException() {
    super("movienotfound");
  }
}
