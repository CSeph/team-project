package interface_adapter.search_movie;

import java.util.ArrayList;
import java.util.List;
import use_case.search_movie.MovieResult;

/**
 * Stores the display values used by the existing search screen.
 *
 * <ul>
 *   <li>Input: The search presenter supplies the submitted query, results, genres, and errors.
 *   <li>Action: Stores the display values used by the existing search screen.
 *   <li>Output: The search view model exposes this state to its registered view.
 * </ul>
 *
 * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
 *
 * <p>Pattern: State holder in the Observer presentation structure.
 */
public class SearchMovieState {

  private String query = "";
  private List<MovieResult> results = new ArrayList<>();
  private List<String> availableGenres = new ArrayList<>();
  private String errorMessage;

  /**
   * Returns the title last presented by the search presenter without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the title last presented by the search
   *       presenter.
   *   <li>Action: Returns the title last presented by the search presenter without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the title last presented by the
   *       search presenter.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @return title last presented by the search presenter
   */
  public String getQuery() {
    return query;
  }

  /**
   * Stores the supplied title last presented by the search presenter for the current presentation.
   *
   * <ul>
   *   <li>Input: The search presenter or UI adapter supplies the title last presented by the search
   *       presenter.
   *   <li>Action: Stores the supplied title last presented by the search presenter for the current
   *       presentation.
   *   <li>Output: The view model exposes the new value on the next observer notification.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @param query title entered in the search control or supplied by a backend caller
   */
  public void setQuery(String query) {
    this.query = query;
  }

  /**
   * Returns the current presented movie-card results without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the current presented movie-card results.
   *   <li>Action: Returns the current presented movie-card results without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the current presented movie-
   *       card results.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @return current presented movie-card results
   */
  public List<MovieResult> getResults() {
    return results;
  }

  /**
   * Stores the supplied current presented movie-card results for the current presentation.
   *
   * <ul>
   *   <li>Input: The search presenter or UI adapter supplies the current presented movie-card
   *       results.
   *   <li>Action: Stores the supplied current presented movie-card results for the current
   *       presentation.
   *   <li>Output: The view model exposes the new value on the next observer notification.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @param results matching movie-card results produced by the interactor
   */
  public void setResults(List<MovieResult> results) {
    this.results = new ArrayList<>(results);
  }

  /**
   * Returns the current genre-filter choices without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the current genre-filter choices.
   *   <li>Action: Returns the current genre-filter choices without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the current genre-filter
   *       choices.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @return current genre-filter choices
   */
  public List<String> getAvailableGenres() {
    return availableGenres;
  }

  /**
   * Stores the supplied current genre-filter choices for the current presentation.
   *
   * <ul>
   *   <li>Input: The search presenter or UI adapter supplies the current genre-filter choices.
   *   <li>Action: Stores the supplied current genre-filter choices for the current presentation.
   *   <li>Output: The view model exposes the new value on the next observer notification.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @param availableGenres value supplied by the calling component
   */
  public void setAvailableGenres(List<String> availableGenres) {
    this.availableGenres = new ArrayList<>(availableGenres);
  }

  /**
   * Returns the readable search error, or null when successful without performing I/O.
   *
   * <ul>
   *   <li>Input: The presenter or controller has stored the readable search error, or null when
   *       successful.
   *   <li>Action: Returns the readable search error, or null when successful without performing
   *       I/O.
   *   <li>Output: The calling presenter, view, or use case receive the readable search error, or
   *       null when successful.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @return readable search error, or null when successful
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Stores the supplied readable search error, or null when successful for the current
   * presentation.
   *
   * <ul>
   *   <li>Input: The search presenter or UI adapter supplies the readable search error, or null
   *       when successful.
   *   <li>Action: Stores the supplied readable search error, or null when successful for the
   *       current presentation.
   *   <li>Output: The view model exposes the new value on the next observer notification.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation state separate from HTTP and use-case execution.
   *
   * <p>Pattern: State holder in the Observer presentation structure.
   *
   * @param errorMessage readable failure supplied by the presenter or interactor
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
