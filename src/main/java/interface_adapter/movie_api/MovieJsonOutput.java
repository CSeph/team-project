package interface_adapter.movie_api;

import org.json.JSONObject;

/**
 * Exposes native provider fields as JSON without leaking JSON into business-rule classes.
 *
 * <ul>
 *   <li>Input: Teammate adapters or backend tools supply title queries and selected movie
 *       identities.
 *   <li>Action: Exposes native provider fields as JSON without leaking JSON into business-rule
 *       classes.
 *   <li>Output: Calling outer-layer code receives a fresh JSON object or a typed retrieval failure.
 * </ul>
 *
 * <p>SOLID: ISP gives JSON consumers only the search and details operations they need.
 *
 * <p>Pattern: Facade interface for the JSON presentation Adapter.
 */
public interface MovieJsonOutput {
  /**
   * Runs the search use case and presents native provider fields under an items array.
   *
   * <ul>
   *   <li>Input: A teammate adapter or backend tool supplies a movie-title query.
   *   <li>Action: Runs the search use case and presents native provider fields under an items
   *       array.
   *   <li>Output: The caller receives a fresh JSON object, or a typed not-found/service failure.
   * </ul>
   *
   * <p>SOLID: ISP gives JSON consumers only the search and details operations they need.
   *
   * <p>Pattern: Facade interface for the JSON presentation Adapter.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @return a fresh JSON object containing matching native items
   */
  JSONObject search(String query);

  /**
   * Runs the details use case and presents native item fields with available ratings.
   *
   * <ul>
   *   <li>Input: A teammate adapter or backend tool supplies an identity returned by search.
   *   <li>Action: Runs the details use case and presents native item fields with available ratings.
   *   <li>Output: The caller receives fresh native JSON; ratings is null when report retrieval
   *       failed.
   * </ul>
   *
   * <p>SOLID: ISP gives JSON consumers only the search and details operations they need.
   *
   * <p>Pattern: Facade interface for the JSON presentation Adapter.
   *
   * @param id provider identity supplied by the selecting caller
   * @return a fresh JSON object containing the selected native item fields
   */
  JSONObject details(String id);
}
