package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;

/** Carries a non-null immutable movie without presentation-library dependencies. */
public final class MovieDetailsOutputData {
  private final Movie movie;

  /**
   * @param movie immutable movie supplied by a provider or use case
   * @throws NullPointerException if movie is null
   */
  public MovieDetailsOutputData(Movie movie) {
    this.movie = Objects.requireNonNull(movie);
  }

  /**
   * @return immutable movie returned by the details interactor
   */
  public Movie getMovie() {
    return movie;
  }
}
