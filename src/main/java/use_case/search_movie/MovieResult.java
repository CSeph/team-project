package use_case.search_movie;

import entity.movie.Movie;
import java.util.List;
import java.util.Map;

/**
 * Movie-card metadata and immutable native API values carried across the search output boundary.
 */
public class MovieResult {

  private final String id;
  private final String title;
  private final int releaseYear;
  private final String posterUrl;
  private final double voteAverage;
  private final Map<String, Object> apiData;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param id movie identifier supplied by the provider
   * @param title title
   * @param releaseYear release-year filter, or null to omit this filter
   * @param posterUrl poster address, or null when unavailable
   * @param voteAverage available rating, or NaN when the provider supplies no comparable rating
   */
  public MovieResult(
      String id, String title, int releaseYear, String posterUrl, double voteAverage) {
    this(new Movie(id, title, releaseYear, posterUrl, List.of(), voteAverage, null));
  }

  /** Copies a search result without discarding native API fields. */
  public MovieResult(Movie movie) {
    this.apiData = movie.getApiData();
    this.id = movie.getId();
    this.title = movie.getTitle();
    this.releaseYear = movie.getReleaseYear();
    this.posterUrl = movie.getPosterUrl();
    this.voteAverage = movie.getVoteAverage();
  }

  public Map<String, Object> getApiData() {
    return apiData;
  }

  public String getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public int getReleaseYear() {
    return releaseYear;
  }

  public String getPosterUrl() {
    return posterUrl;
  }

  public double getVoteAverage() {
    return voteAverage;
  }
}
