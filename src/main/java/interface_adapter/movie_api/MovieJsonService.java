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

/** Presents application responses as fresh native-field JSON through the Output 1 interface. */
public final class MovieJsonService implements MovieJsonOutput {
  private final Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> searches;
  private final Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> details;

  /** Injects factories for per-call output boundaries, making concurrent callers independent. */
  public MovieJsonService(
      Function<SearchMovieOutputBoundary, SearchMovieInputBoundary> searches,
      Function<MovieDetailsOutputBoundary, MovieDetailsInputBoundary> details) {
    this.searches = Objects.requireNonNull(searches);
    this.details = Objects.requireNonNull(details);
  }

  @Override
  public JSONObject search(String query) {
    final Capture output = new Capture();
    searches.apply(output).execute(new SearchMovieInputData(query, List.of()));
    return output.result();
  }

  @Override
  public JSONObject details(String id) {
    final Capture output = new Capture();
    details.apply(output).execute(id);
    return output.result();
  }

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

  private static final class Capture
      implements SearchMovieOutputBoundary, MovieDetailsOutputBoundary {
    private JSONObject value;
    private String error;
    private String code;

    @Override
    public void prepareSuccessView(SearchMovieOutputData output) {
      final JSONArray items = new JSONArray();
      for (MovieResult item : output.getResults()) {
        items.put(jsonValue(item.getApiData()));
      }
      value = new JSONObject().put("items", items);
    }

    @Override
    public void prepareSuccessView(MovieDetailsOutputData output) {
      value = (JSONObject) jsonValue(output.getMovie().getApiData());
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }

    @Override
    public void prepareFailure(String failureCode, String message) {
      code = failureCode;
      error = message;
    }

    @Override
    public void prepareFilterOptionsView(List<String> genres) {
      // Search metadata is not part of the native items response.
    }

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
