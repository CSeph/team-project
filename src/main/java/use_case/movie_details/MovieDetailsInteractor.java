package use_case.movie_details;

import entity.movie.Movie;
import java.util.Objects;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.MovieNotFoundException;

/** Retrieves selected-movie metadata through an inward-facing data-access interface. */
public final class MovieDetailsInteractor implements MovieDetailsInputBoundary {
  private final MovieDetailsDataAccessInterface movies;
  private final MovieDetailsOutputBoundary output;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param movies movie catalogue or movie retrieval port used by this component
   * @param output boundary receiving successful details or a retrieval failure
   */
  public MovieDetailsInteractor(
      MovieDetailsDataAccessInterface movies, MovieDetailsOutputBoundary output) {
    this.movies = Objects.requireNonNull(movies);
    this.output = Objects.requireNonNull(output);
  }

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
