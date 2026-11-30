package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/**
 * Validates the selection, retrieves metadata, and verifies the returned identity.
 *
 * <ul>
 *   <li>Input: The details input boundary supplies the identity selected from search results.
 *   <li>Action: Validates the selection, retrieves metadata, and verifies the returned identity.
 *   <li>Output: The details output boundary receives the movie DTO or a coded failure.
 * </ul>
 *
 * <p>SOLID: DIP keeps retrieval rules dependent on data and output interfaces.
 *
 * <p>Pattern: Use-case coordinator using Adapter ports.
 */
public final class MovieDetailsInteractor implements MovieDetailsInputBoundary {
  private final MovieDetailsDataAccessInterface movies;
  private final MovieDetailsOutputBoundary output;

  /**
   * Stores the provider/output ports needed for the selected-movie operation.
   *
   * <ul>
   *   <li>Input: The composition root supplies the details provider and presentation interfaces.
   *   <li>Action: Stores the provider/output ports needed for the selected-movie operation.
   *   <li>Output: The caller receives an application input-boundary implementation.
   * </ul>
   *
   * <p>SOLID: DIP keeps retrieval rules dependent on data and output interfaces.
   *
   * <p>Pattern: Use-case coordinator using Adapter ports.
   *
   * @param movies movie retrieval port injected by composition
   * @param output response DTO or output port supplied by the caller
   */
  public MovieDetailsInteractor(
      MovieDetailsDataAccessInterface movies, MovieDetailsOutputBoundary output) {
    this.movies = Objects.requireNonNull(movies);
    this.output = Objects.requireNonNull(output);
  }

  /**
   * Validates the identity, retrieves the movie, and verifies that the response matches.
   *
   * <ul>
   *   <li>Input: A selecting controller or JSON facade supplies an identity returned by search.
   *   <li>Action: Validates the identity, retrieves the movie, and verifies that the response
   *       matches.
   *   <li>Output: The details output boundary receives a movie DTO or a coded failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps retrieval rules dependent on data and output interfaces.
   *
   * <p>Pattern: Use-case coordinator using Adapter ports.
   *
   * @param id provider identity supplied by the selecting caller
   */
  @Override
  public void execute(String id) {
    if (id == null || id.isBlank()) {
      output.prepareFailure("invalidid", "Select a movie from the search results.");
      return;
    }
    final Movie movie;
    try {
      movie = movies.getMovie(id.trim());
    } catch (MovieNotFoundException exception) {
      output.prepareFailure("movienotfound", "movienotfound");
      return;
    } catch (MovieDataAccessException exception) {
      output.prepareFailure("serviceunavailable", exception.getMessage());
      return;
    }
    if (movie == null) {
      output.prepareFailure("movienotfound", "movienotfound");
    } else if (!id.trim().equals(movie.getId())) {
      output.prepareFailure("invalidresponse", "The service returned a different movie identity.");
    } else {
      output.prepareSuccessView(new MovieDetailsOutputData(movie));
    }
  }
}
