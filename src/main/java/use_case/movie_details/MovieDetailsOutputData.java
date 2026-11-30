package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;

/** Immutable movie-details response independent of Swing, HTTP, and JSON libraries. */
public final class MovieDetailsOutputData {
  private final Movie movie;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param movie movie result to display
   */
  public MovieDetailsOutputData(Movie movie) {
    this.movie = Objects.requireNonNull(movie);
  }

  public Movie getMovie() {
    return movie;
  }
}
