package use_case.search_movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores an independent result-list snapshot for one completed search.
 *
 * <ul>
 *   <li>Input: The search interactor supplies the trimmed query and matching movie-card results.
 *   <li>Action: Stores an independent result-list snapshot for one completed search.
 *   <li>Output: The output boundary delivers this DTO to a Swing or JSON presenter.
 * </ul>
 *
 * <p>SOLID: SRP separates response data from its visual or JSON representation.
 *
 * <p>Pattern: Boundary DTO in the Adapter structure.
 */
public class SearchMovieOutputData {
  private final String query;
  private final List<MovieResult> results;

  /**
   * Copies results so later changes to the producer list do not change this response.
   *
   * <ul>
   *   <li>Input: The search interactor supplies the trimmed title and matching result list.
   *   <li>Action: Copies results so later changes to the producer list do not change this response.
   *   <li>Output: The output boundary passes this response to the selected presenter.
   * </ul>
   *
   * <p>SOLID: SRP separates response data from its visual or JSON representation.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @param results matching movie-card results produced by the interactor
   */
  public SearchMovieOutputData(String query, List<MovieResult> results) {
    this.query = query;
    this.results = new ArrayList<>(results);
  }

  /**
   * Returns the trimmed title processed by the interactor without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the trimmed title processed by the interactor.
   *   <li>Action: Returns the trimmed title processed by the interactor without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the trimmed title processed by
   *       the interactor.
   * </ul>
   *
   * <p>SOLID: SRP separates response data from its visual or JSON representation.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return trimmed title processed by the interactor
   */
  public String getQuery() {
    return query;
  }

  /**
   * Returns the immutable matching movie-card results without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable matching movie-card results.
   *   <li>Action: Returns the immutable matching movie-card results without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the immutable matching
   *       movie-card results.
   * </ul>
   *
   * <p>SOLID: SRP separates response data from its visual or JSON representation.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return immutable matching movie-card results
   */
  public List<MovieResult> getResults() {
    return Collections.unmodifiableList(results);
  }
}
