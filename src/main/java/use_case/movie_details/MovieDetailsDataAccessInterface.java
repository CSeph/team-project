package use_case.movie_details;

import entity.movie.Movie;

/** Metadata retrieval port implemented by an interchangeable external provider. */
public interface MovieDetailsDataAccessInterface {
  /** Retrieves one movie; throws a data-access exception if unavailable. */
  Movie getMovie(String id);
}
