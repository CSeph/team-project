package use_case.search_movie;

import entity.movie.Movie;
import java.util.List;
import java.util.Map;

/**
 * Carries card fields and immutable native API values without a JSON-library dependency.
 *
 * <ul>
 *   <li>Input: The search interactor or an existing profile adapter supplies movie metadata.
 *   <li>Action: Carries card fields and immutable native API values without a JSON-library
 *       dependency.
 *   <li>Output: Search/profile presenters build movie cards, while the JSON adapter reads native
 *       fields.
 * </ul>
 *
 * <p>SOLID: SRP limits this DTO to transporting movie-result values.
 *
 * <p>Pattern: Boundary DTO in the Adapter structure.
 */
public class MovieResult {

  private final String id;
  private final String title;
  private final int releaseYear;
  private final String posterUrl;
  private final double voteAverage;
  private final Map<String, Object> apiData;

  /**
   * Copies card metadata and keeps immutable native API fields when they are available.
   *
   * <ul>
   *   <li>Input: The search/profile use case supplies a movie entity or the legacy five card
   *       fields.
   *   <li>Action: Copies card metadata and keeps immutable native API fields when they are
   *       available.
   *   <li>Output: A presenter receives values for a movie card or native JSON result.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @param id provider identity supplied by the selecting caller
   * @param title movie title supplied by the provider
   * @param releaseYear release year, with zero representing unknown metadata
   * @param posterUrl poster address, or null when absent
   * @param voteAverage available movie score, or NaN when unknown
   */
  public MovieResult(
      String id, String title, int releaseYear, String posterUrl, double voteAverage) {
    this(new Movie(id, title, releaseYear, posterUrl, List.of(), voteAverage, null));
  }

  /**
   * Copies card metadata and keeps immutable native API fields when they are available.
   *
   * <ul>
   *   <li>Input: The search/profile use case supplies a movie entity or the legacy five card
   *       fields.
   *   <li>Action: Copies card metadata and keeps immutable native API fields when they are
   *       available.
   *   <li>Output: A presenter receives values for a movie card or native JSON result.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @param movie immutable movie supplied by a provider or use case
   */
  public MovieResult(Movie movie) {
    this.apiData = movie.getApiData();
    this.id = movie.getId();
    this.title = movie.getTitle();
    this.releaseYear = movie.getReleaseYear();
    this.posterUrl = movie.getPosterUrl();
    this.voteAverage = movie.getVoteAverage();
  }

  /**
   * Returns the immutable native provider fields retained from the movie without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the immutable native provider fields retained from the
   *       movie.
   *   <li>Action: Returns the immutable native provider fields retained from the movie without
   *       performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the immutable native provider
   *       fields retained from the movie.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return immutable native provider fields retained from the movie
   */
  public Map<String, Object> getApiData() {
    return apiData;
  }

  /**
   * Returns the movie identity used for details selection without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie identity used for details selection.
   *   <li>Action: Returns the movie identity used for details selection without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the movie identity used for
   *       details selection.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return movie identity used for details selection
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the movie-card title without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie-card title.
   *   <li>Action: Returns the movie-card title without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the movie-card title.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return movie-card title
   */
  public String getTitle() {
    return title;
  }

  /**
   * Returns the release year, or zero when unknown without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the release year, or zero when unknown.
   *   <li>Action: Returns the release year, or zero when unknown without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the release year, or zero when
   *       unknown.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return release year, or zero when unknown
   */
  public int getReleaseYear() {
    return releaseYear;
  }

  /**
   * Returns the poster address, or null when unavailable without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the poster address, or null when unavailable.
   *   <li>Action: Returns the poster address, or null when unavailable without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the poster address, or null when
   *       unavailable.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return poster address, or null when unavailable
   */
  public String getPosterUrl() {
    return posterUrl;
  }

  /**
   * Returns the movie score, or NaN when unavailable without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the movie score, or NaN when unavailable.
   *   <li>Action: Returns the movie score, or NaN when unavailable without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the movie score, or NaN when
   *       unavailable.
   * </ul>
   *
   * <p>SOLID: SRP limits this DTO to transporting movie-result values.
   *
   * <p>Pattern: Boundary DTO in the Adapter structure.
   *
   * @return movie score, or NaN when unavailable
   */
  public double getVoteAverage() {
    return voteAverage;
  }
}
