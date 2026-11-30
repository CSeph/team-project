package use_case.search_movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import use_case.search_movie.filter.MovieFilter;

/** Movie title and filter strategies supplied to the search application. */
public class SearchMovieInputData {

  private final String query;
  private final List<MovieFilter> filters;

  /**
   * Stores the inputs supplied to this application operation.
   *
   * @param query movie title supplied by the caller
   * @param filters filter strategies to apply; null is treated as no filters
   */
  public SearchMovieInputData(String query, List<MovieFilter> filters) {
    this.query = query;
    this.filters = filters == null ? new ArrayList<>() : List.copyOf(filters);
  }

  public String getQuery() {
    return query;
  }

  public List<MovieFilter> getFilters() {
    return Collections.unmodifiableList(filters);
  }
}
