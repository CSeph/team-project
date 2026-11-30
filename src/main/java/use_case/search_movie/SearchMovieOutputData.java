package use_case.search_movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The submitted query and immutable search-result list supplied to a presenter. */
public class SearchMovieOutputData {
  private final String query;
  private final List<MovieResult> results;

  /**
   * Stores the result values produced by this application operation.
   *
   * @param query movie title supplied by the caller
   * @param results movie-card results matching the request
   */
  public SearchMovieOutputData(String query, List<MovieResult> results) {
    this.query = query;
    this.results = new ArrayList<>(results);
  }

  public String getQuery() {
    return query;
  }

  public List<MovieResult> getResults() {
    return Collections.unmodifiableList(results);
  }
}
