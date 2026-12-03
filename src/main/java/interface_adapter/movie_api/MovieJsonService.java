package interface_adapter.movie_api;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsInputBoundary;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;
import use_case.search_movie.MovieNotFoundException;
import use_case.search_movie.MovieResult;
import use_case.search_movie.SearchMovieInputBoundary;
import use_case.search_movie.SearchMovieInputData;
import use_case.search_movie.SearchMovieOutputBoundary;
import use_case.search_movie.SearchMovieOutputData;

/**
 * Invokes existing search/details boundaries and maps their results into native JSON.
 *
 * <ul>
 *   <li>Input: Backend callers supply queries/identities and composition injects use-case
 *       factories.
 *   <li>Action: Invokes existing search/details boundaries and maps their results into native JSON.
 *   <li>Output: The calling adapter receives an independent JSON object for each request.
 * </ul>
 *
 * <p>SOLID: DIP keeps JSON presentation dependent on application input/output contracts.
 *
 * <p>Pattern: Facade over existing use cases and Adapter from DTOs to JSON.
 */
public final class MovieJsonService implements MovieJsonOutput {
  private final Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> searches;
  private final Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> details;

  /**
   * Stores factories so each call has its own output-capture state.
   *
   * <ul>
   *   <li>Input: The composition root supplies the existing search and details use-case factories.
   *   <li>Action: Stores factories so each call has its own output-capture state.
   *   <li>Output: Backend callers receive the MovieJsonOutput facade implementation.
   * </ul>
   *
   * <p>SOLID: DIP keeps JSON presentation dependent on application input/output contracts.
   *
   * <p>Pattern: Facade over existing use cases and Adapter from DTOs to JSON.
   *
   * @param searches factory that connects search input and output boundaries
   * @param details factory that connects details input and output boundaries
   */
  public MovieJsonService(
      Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> searches,
      Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> details) {
    this.searches = Objects.requireNonNull(searches);
    this.details = Objects.requireNonNull(details);
  }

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
   * <p>SOLID: DIP keeps JSON presentation dependent on application input/output contracts.
   *
   * <p>Pattern: Facade over existing use cases and Adapter from DTOs to JSON.
   *
   * @param query title entered in the search control or supplied by a backend caller
   * @return a fresh JSON object containing matching native items
   */
  @Override
  public JSONObject search(String query) {
    final Capture output = new Capture();
    searches.apply(output).execute(new SearchMovieInputData(query, List.of()));
    return output.result();
  }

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
   * <p>SOLID: DIP keeps JSON presentation dependent on application input/output contracts.
   *
   * <p>Pattern: Facade over existing use cases and Adapter from DTOs to JSON.
   *
   * @param id provider identity supplied by the selecting caller
   * @return a fresh JSON object containing the selected native item fields
   */
  @Override
  public JSONObject details(String id) {
    final Capture output = new Capture();
    details.apply(output).execute(id);
    return output.result();
  }

  /**
   * Recursively converts it to fresh JSON containers and explicit JSON nulls.
   *
   * <ul>
   *   <li>Input: A response mapper supplies a plain-Java scalar, map, or list from a movie
   *       snapshot.
   *   <li>Action: Recursively converts it to fresh JSON containers and explicit JSON nulls.
   *   <li>Output: The response capture receives values without exposing JSON inside the
   *       business-rule layer.
   * </ul>
   *
   * <p>SOLID: DIP keeps JSON presentation dependent on application input/output contracts.
   *
   * <p>Pattern: Facade over existing use cases and Adapter from DTOs to JSON.
   *
   * @param value value supplied by the calling presenter or copier
   * @return fresh JSON-compatible representation
   */
  private static Object jsonValue(Object value) {
    if (value == null) {
      return JSONObject.NULL;
    }
    if (value instanceof Map<?, ?>) {
      final JSONObject output = new JSONObject();
      ((Map<?, ?>) value).forEach((key, item) -> output.put((String) key, jsonValue(item)));
      return output;
    }
    if (value instanceof List<?>) {
      final JSONArray output = new JSONArray();
      for (Object item : (List<?>) value) {
        output.put(jsonValue(item));
      }
      return output;
    }
    return value;
  }

  /**
   * Captures native values or errors without sharing state across concurrent callers.
   *
   * <ul>
   *   <li>Input: One synchronous search or details interactor calls this request-local output
   *       boundary.
   *   <li>Action: Captures native values or errors without sharing state across concurrent callers.
   *   <li>Output: MovieJsonService returns the captured JSON or raises the captured failure.
   * </ul>
   *
   * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
   * facade.
   *
   * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
   */
  private static final class Capture
      implements SearchMovieOutputBoundary, MovieDetailsOutputBoundary {
    private JSONObject value;
    private String error;
    private String code;

    /**
     * Builds native JSON from that response without changing the immutable entity.
     *
     * <ul>
     *   <li>Input: The search or details interactor supplies its successful response DTO.
     *   <li>Action: Builds native JSON from that response without changing the immutable entity.
     *   <li>Output: The facade result method receives a request-local JSON response.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @param output response DTO or output port supplied by the caller
     */
    @Override
    public void prepareSuccessView(SearchMovieOutputData output) {
      final JSONArray items = new JSONArray();
      for (MovieResult item : output.getResults()) {
        items.put(jsonValue(item.getApiData()));
      }
      value = new JSONObject().put("items", items);
    }

    /**
     * Builds native JSON from that response without changing the immutable entity.
     *
     * <ul>
     *   <li>Input: The search or details interactor supplies its successful response DTO.
     *   <li>Action: Builds native JSON from that response without changing the immutable entity.
     *   <li>Output: The facade result method receives a request-local JSON response.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @param output response DTO or output port supplied by the caller
     */
    @Override
    public void prepareSuccessView(MovieDetailsOutputData output) {
      value = (JSONObject) jsonValue(output.getMovie().getApiData());
    }

    /**
     * Stores the failure on this request-local capture.
     *
     * <ul>
     *   <li>Input: A search/details interactor supplies a readable retrieval failure.
     *   <li>Action: Stores the failure on this request-local capture.
     *   <li>Output: The facade result method raises the corresponding data-access exception.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @param message readable application failure message
     */
    @Override
    public void prepareFailView(String message) {
      error = message;
    }

    /**
     * Stores both values so not-found and service failures remain distinguishable.
     *
     * <ul>
     *   <li>Input: A search/details interactor supplies a stable failure code and readable message.
     *   <li>Action: Stores both values so not-found and service failures remain distinguishable.
     *   <li>Output: The facade result method raises a typed not-found or data-access exception.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @param failureCode stable application failure code
     * @param message readable application failure message
     */
    @Override
    public void prepareFailure(String failureCode, String message) {
      code = failureCode;
      error = message;
    }

    /**
     * Leaves the native items response unchanged because filter controls are a separate output.
     *
     * <ul>
     *   <li>Input: The search interactor supplies available genres while using the shared output
     *       contract.
     *   <li>Action: Leaves the native items response unchanged because filter controls are a
     *       separate output.
     *   <li>Output: No JSON field is added; the capture retains only its search/details outcome.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @param genres genre labels from the provider or selected search controls
     */
    @Override
    public void prepareFilterOptionsView(List<String> genres) {
      // Search metadata is not part of the native items response.
    }

    /**
     * Returns the response or translates the captured error into the existing exception contract.
     *
     * <ul>
     *   <li>Input: The synchronous use case has populated this request-local response or failure.
     *   <li>Action: Returns the response or translates the captured error into the existing
     *       exception contract.
     *   <li>Output: The JSON facade caller receives native JSON or a typed failure.
     * </ul>
     *
     * <p>SOLID: ISP lets one request-local adapter consume the output operations needed by the
     * facade.
     *
     * <p>Pattern: Request-scoped output Adapter; no extra use-case interactor.
     *
     * @return the request-local JSON response
     */
    private JSONObject result() {
      if ("movienotfound".equals(code)) {
        throw new MovieNotFoundException();
      }
      if (error != null) {
        throw new MovieDataAccessException(error);
      }
      if (value == null) {
        throw new IllegalStateException("The synchronous use case did not produce an output.");
      }
      return value;
    }
  }
}
