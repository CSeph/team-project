package use_case.search_movie;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.search_movie.filter.MovieFilter;

/**
 * Validates the title, retrieves movies, and applies the selected filter strategies.
 *
 * <ul>
 *   <li>Input: The search input boundary supplies a title request or filter-options request.
 *   <li>Action: Validates the title, retrieves movies, and applies the selected filter strategies.
 *   <li>Output: The output boundary receives matching DTOs, genre choices, or an actionable
 *       failure.
 * </ul>
 *
 * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
 *
 * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
 */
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
   * Stores those two application-owned boundaries.
   *
   * <ul>
   *   <li>Input: The composition root supplies the search provider and presentation interfaces.
   *   <li>Action: Stores those two application-owned boundaries.
   *   <li>Output: The caller receives a search input-boundary implementation without framework
   *       dependencies.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   *
   * @param movieDataAccess search retrieval port injected by composition
   * @param presenter application output boundary supplied by composition
   */
  public SearchMovieInteractor(
      SearchMovieDataAccessInterface movieDataAccess, SearchMovieOutputBoundary presenter) {
    this.movieDataAccess = movieDataAccess;
    this.presenter = presenter;
  }

  /**
   * Validates the query, retrieves candidates, and applies all selected filter strategies.
   *
   * <ul>
   *   <li>Input: The search controller or JSON adapter supplies SearchMovieInputData.
   *   <li>Action: Validates the query, retrieves candidates, and applies all selected filter
   *       strategies.
   *   <li>Output: The search output boundary receives matching card DTOs or an actionable failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   *
   * @param inputData search request supplied by the controller or JSON adapter
   */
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
    } catch (MovieServiceException exception) {
      final String message = exception.getMessage();
      presenter.prepareFailure(
          "serviceunavailable",
          message == null || message.isBlank() ? SEARCH_FAILED_MESSAGE : message);
      return;
    } catch (MovieDataAccessException exception) {
      presenter.prepareFailure("serviceunavailable", SEARCH_FAILED_MESSAGE);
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

  /**
   * Loads and sorts the provider genres through the search data-access interface.
   *
   * <ul>
   *   <li>Input: The search screen/controller requests current genre choices without a title.
   *   <li>Action: Loads and sorts the provider genres through the search data-access interface.
   *   <li>Output: The output boundary receives genre choices or a readable load failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   */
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

  /**
   * Keeps candidates accepted by every selected strategy in provider order.
   *
   * <ul>
   *   <li>Input: The search operation supplies provider candidates and the selected filter
   *       strategies.
   *   <li>Action: Keeps candidates accepted by every selected strategy in provider order.
   *   <li>Output: The search operation receives the movie list used to construct output DTOs.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   *
   * @param movies movie retrieval port injected by composition
   * @param filters selected filter strategies; a null list means no filters
   * @return movies accepted by every selected strategy
   */
  private List<Movie> applyFilters(List<Movie> movies, List<MovieFilter> filters) {
    final List<Movie> kept = new ArrayList<>();
    for (Movie movie : movies) {
      if (passesAll(movie, filters)) {
        kept.add(movie);
      }
    }
    return kept;
  }

  /**
   * Short-circuits when any strategy rejects the movie.
   *
   * <ul>
   *   <li>Input: The filter loop supplies one movie and all selected strategies.
   *   <li>Action: Short-circuits when any strategy rejects the movie.
   *   <li>Output: The filter loop receives the combined boolean decision.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @param filters selected filter strategies; a null list means no filters
   * @return whether all selected strategies accept the movie
   */
  private boolean passesAll(Movie movie, List<MovieFilter> filters) {
    for (MovieFilter filter : filters) {
      if (!filter.matches(movie)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Copies its card fields and native provider values into the output DTO.
   *
   * <ul>
   *   <li>Input: The search operation supplies one accepted immutable movie.
   *   <li>Action: Copies its card fields and native provider values into the output DTO.
   *   <li>Output: The search response list receives a MovieResult for presentation.
   * </ul>
   *
   * <p>SOLID: DIP keeps search rules dependent on provider and presenter interfaces.
   *
   * <p>Pattern: Use-case coordinator using Strategy filters and Adapter ports.
   *
   * @param movie immutable movie supplied by a provider or use case
   * @return movie-card DTO preserving native fields
   */
  private MovieResult toResult(Movie movie) {
    return new MovieResult(movie);
  }
}
