package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/** Validates the selection, retrieves metadata, and verifies the returned identity. */
public final class MovieDetailsInteractor implements MovieDetailsInputBoundary {
  private final MovieDetailsDataAccessInterface movies;
  private final MovieDetailsOutputBoundary output;

  /**
   * Creates a movie details interactor with its retrieval and output boundaries.
   *
   * @param movies movie retrieval port injected by composition
   * @param output response DTO or output port supplied by the caller
   * @throws NullPointerException if either injected boundary is null
   */
  public MovieDetailsInteractor(
      MovieDetailsDataAccessInterface movies, MovieDetailsOutputBoundary output) {
    this.movies = Objects.requireNonNull(movies);
    this.output = Objects.requireNonNull(output);
  }

  /**
   * Validates the selection and presents the matching movie or a retrieval failure.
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
