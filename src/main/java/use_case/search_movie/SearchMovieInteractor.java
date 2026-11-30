package use_case.search_movie;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.filter.MovieFilter;

/** Validates movie searches, applies filter strategies, and reports application outcomes. */
public class SearchMovieInteractor implements SearchMovieInputBoundary {
  public static final String EMPTY_QUERY_MESSAGE = "Enter a movie title.";

  public static final int MAX_QUERY_LENGTH = 200;

  public static final String SEARCH_FAILED_MESSAGE =
      "Movie information could not be loaded. Please retry.";

  public static final String NO_RESULTS_MESSAGE = "No movies were found for \"%s\".";

  public static final String NO_FILTER_MATCH_MESSAGE =
      "No movies match the selected filters. Try changing or clearing them.";

  public static final String FILTER_OPTIONS_FAILED_MESSAGE = "The options could not be loaded.";

  private final SearchMovieDataAccessInterface movieDataAccess;
  private final SearchMovieOutputBoundary presenter;

  /**
   * Connects this use case to its data and presentation boundaries.
   *
   * @param movieDataAccess provider implementing the search application data-access port
   * @param presenter output boundary for application outcomes
   */
  public SearchMovieInteractor(
      SearchMovieDataAccessInterface movieDataAccess, SearchMovieOutputBoundary presenter) {
    this.movieDataAccess = movieDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(SearchMovieInputData inputData) {
    final String query = inputData == null ? null : inputData.getQuery();
    if (query == null || query.isBlank()) {
      presenter.prepareFailure("invalidquery", EMPTY_QUERY_MESSAGE);
      return;
    }
    final String trimmedQuery = query.trim();
    if (trimmedQuery.length() > MAX_QUERY_LENGTH) {
      presenter.prepareFailure("invalidquery", "Enter a movie title of at most 200 characters.");
      return;
    }

    final List<Movie> movies;
    try {
      movies = movieDataAccess.searchByTitle(trimmedQuery);
    } catch (MovieNotFoundException exception) {
      presenter.prepareFailure("movienotfound", String.format(NO_RESULTS_MESSAGE, trimmedQuery));
      return;
    } catch (MovieDataAccessException exception) {
      final String message = exception.getMessage();
      presenter.prepareFailure(
          "serviceunavailable",
          message == null || message.isBlank() ? SEARCH_FAILED_MESSAGE : message);
      return;
    }

    if (movies.isEmpty()) {
      presenter.prepareFailure("movienotfound", String.format(NO_RESULTS_MESSAGE, trimmedQuery));
      return;
    }

    final List<Movie> filteredMovies = applyFilters(movies, inputData.getFilters());
    if (filteredMovies.isEmpty()) {
      presenter.prepareFailView(NO_FILTER_MATCH_MESSAGE);
      return;
    }

    final List<MovieResult> results = new ArrayList<>();
    for (Movie movie : filteredMovies) {
      results.add(toResult(movie));
    }
    presenter.prepareSuccessView(new SearchMovieOutputData(trimmedQuery, results));
  }

  @Override
  public void loadFilterOptions() {
    try {
      final List<String> genres = new ArrayList<>(movieDataAccess.getAvailableGenres());
      genres.sort(String.CASE_INSENSITIVE_ORDER);
      presenter.prepareFilterOptionsView(genres);
    } catch (MovieDataAccessException exception) {
      presenter.prepareFailView(FILTER_OPTIONS_FAILED_MESSAGE);
    }
  }

  private List<Movie> applyFilters(List<Movie> movies, List<MovieFilter> filters) {
    final List<Movie> kept = new ArrayList<>();
    for (Movie movie : movies) {
      if (passesAll(movie, filters)) {
        kept.add(movie);
      }
    }
    return kept;
  }

  private boolean passesAll(Movie movie, List<MovieFilter> filters) {
    for (MovieFilter filter : filters) {
      if (!filter.matches(movie)) {
        return false;
      }
    }
    return true;
  }

  private MovieResult toResult(Movie movie) {
    return new MovieResult(movie);
  }
}
