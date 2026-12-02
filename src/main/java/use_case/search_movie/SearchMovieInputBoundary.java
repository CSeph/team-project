package use_case.search_movie;

/**
 * Defines the application operations that do not depend on Swing or HTTP.
 *
 * <ul>
 *   <li>Input: Search controllers and the JSON adapter submit title requests or filter-option
 *       requests.
 *   <li>Action: Defines the application operations that do not depend on Swing or HTTP.
 *   <li>Output: Implementing search interactors process requests through their output boundary.
 * </ul>
 *
 * <p>SOLID: DIP makes outer callers depend on an application-owned interface.
 *
 * <p>Pattern: Input port in the Adapter structure; asynchronous implementations use Decorator.
 */
public interface SearchMovieInputBoundary {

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
   * <p>SOLID: DIP makes outer callers depend on an application-owned interface.
   *
   * <p>Pattern: Input port in the Adapter structure; asynchronous implementations use Decorator.
   *
   * @param inputData search request supplied by the controller or JSON adapter
   */
  void execute(SearchMovieInputData inputData);

  /**
   * Loads and sorts the provider genres through the search data-access interface.
   *
   * <ul>
   *   <li>Input: The search screen/controller requests current genre choices without a title.
   *   <li>Action: Loads and sorts the provider genres through the search data-access interface.
   *   <li>Output: The output boundary receives genre choices or a readable load failure.
   * </ul>
   *
   * <p>SOLID: DIP makes outer callers depend on an application-owned interface.
   *
   * <p>Pattern: Input port in the Adapter structure; asynchronous implementations use Decorator.
   */
  void loadFilterOptions();
}
