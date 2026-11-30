package use_case.search_movie;

import entity.movie.Movie;
import java.util.List;

/**
 * Defines movie retrieval operations without choosing a provider or transport.
 *
 * <ul>
 *   <li>Input: The search interactor supplies a validated title or requests available genres.
 *   <li>Action: Defines movie retrieval operations without choosing a provider or transport.
 *   <li>Output: Provider adapters return movie entities and genre names to the interactor.
 * </ul>
 *
 * <p>SOLID: DIP makes movie retrieval depend on an application-owned contract.
 *
 * <p>Pattern: Data-access port implemented by interchangeable Adapters.
 */
public interface SearchMovieDataAccessInterface {

  /**
   * Retrieves matching movie entities through the implementing provider adapter.
   *
   * <ul>
   *   <li>Input: The search interactor supplies a validated, trimmed movie title.
   *   <li>Action: Retrieves matching movie entities through the implementing provider adapter.
   *   <li>Output: The interactor receives candidates, an empty list, or a typed retrieval failure.
   * </ul>
   *
   * <p>SOLID: DIP makes movie retrieval depend on an application-owned contract.
   *
   * <p>Pattern: Data-access port implemented by interchangeable Adapters.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @return matching movie entities, or an empty list when no title matches
   */
  List<Movie> searchByTitle(String query);

  /**
   * Reads genre labels currently available from the implementing provider.
   *
   * <ul>
   *   <li>Input: The search interactor requests choices for the genre-filter controls.
   *   <li>Action: Reads genre labels currently available from the implementing provider.
   *   <li>Output: The interactor receives labels to sort and send through its output boundary.
   * </ul>
   *
   * <p>SOLID: DIP makes movie retrieval depend on an application-owned contract.
   *
   * <p>Pattern: Data-access port implemented by interchangeable Adapters.
   *
   * @return available genre labels for the filter controls
   */
  List<String> getAvailableGenres();
}
