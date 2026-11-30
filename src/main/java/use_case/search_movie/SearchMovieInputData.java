package use_case.search_movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.search_movie.filter.MovieFilter;

/**
 * Copies the submitted filter list into a request snapshot.
 *
 * <ul>
 *   <li>Input: The search controller or JSON adapter supplies a query and filter strategies.
 *   <li>Action: Copies the submitted filter list into a request snapshot.
 *   <li>Output: The search input boundary passes this snapshot to the interactor.
 * </ul>
 *
 * <p>SOLID: SRP keeps request data separate from search execution.
 *
 * <p>Pattern: Boundary DTO in the Adapter structure; contains Strategy objects.
 */
public class SearchMovieInputData {

  private final String query;
  private final List<MovieFilter> filters;

  /**
   * Copies the filters and treats a null list as no filters.
   *
   * <ul>
   *   <li>Input: The search controller or JSON facade supplies a title and optional filter list.
   *   <li>Action: Copies the filters and treats a null list as no filters.
   *   <li>Output: The caller passes the request snapshot to SearchMovieInputBoundary.execute.
   * </ul>
   *
   * <p>SOLID: SRP keeps request data separate from search execution.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure; contains Strategy objects.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @param filters selected filter strategies; a null list means no filters
   */
  public SearchMovieInputData(String query, List<MovieFilter> filters) {
    this.query = query;
    this.filters = filters == null ? new ArrayList<>() : List.copyOf(filters);
  }

  /**
   * Returns the title supplied by the controller or JSON caller without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the title supplied by the controller or JSON caller.
   *   <li>Action: Returns the title supplied by the controller or JSON caller without performing
   *       I/O.
   *   <li>Output: The calling presenter, view, or use case receive the title supplied by the
   *       controller or JSON caller.
   * </ul>
   *
   * <p>SOLID: SRP keeps request data separate from search execution.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure; contains Strategy objects.
   *
   * @return title supplied by the controller or JSON caller
   */
  public String getQuery() {
    return query;
  }

  /**
   * Returns the immutable selected filter strategies without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable selected filter strategies.
   *   <li>Action: Returns the immutable selected filter strategies without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the immutable selected filter
   *       strategies.
   * </ul>
   *
   * <p>SOLID: SRP keeps request data separate from search execution.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure; contains Strategy objects.
   *
   * @return immutable selected filter strategies
   */
  public List<MovieFilter> getFilters() {
    return Collections.unmodifiableList(filters);
  }
}
