package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;

/**
 * Carries a non-null immutable movie without presentation-library dependencies.
 *
 * <ul>
 *   <li>Input: The details interactor supplies the movie returned by its provider port.
 *   <li>Action: Carries a non-null immutable movie without presentation-library dependencies.
 *   <li>Output: The details output boundary delivers this DTO to a Swing or JSON presenter.
 * </ul>
 *
 * <p>SOLID: SRP separates the response payload from formatting and rendering.
 *
 * <p>Pattern: Boundary DTO in the Adapter structure.
 */
public final class MovieDetailsOutputData {
  private final Movie movie;

  /**
   * Requires a non-null movie and stores its immutable reference.
   *
   * <ul>
   *   <li>Input: The details interactor supplies a successfully retrieved movie.
   *   <li>Action: Requires a non-null movie and stores its immutable reference.
   *   <li>Output: The caller sends this response through MovieDetailsOutputBoundary.
   * </ul>
   *
   * <p>SOLID: SRP separates the response payload from formatting and rendering.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @param movie immutable movie supplied by a provider or use case
   */
  public MovieDetailsOutputData(Movie movie) {
    this.movie = Objects.requireNonNull(movie);
  }

  /**
   * Returns the immutable movie returned by the details interactor without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable movie returned by the details interactor.
   *   <li>Action: Returns the immutable movie returned by the details interactor without performing
   *       I/O.
   *   <li>Output: The calling presenter, view, or use case receive the immutable movie returned by
   *       the details interactor.
   * </ul>
   *
   * <p>SOLID: SRP separates the response payload from formatting and rendering.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return immutable movie returned by the details interactor
   */
  public Movie getMovie() {
    return movie;
  }
}
