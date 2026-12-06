package movie_api.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.MovieApiFactory;
import entity.movie.Movie;
import interface_adapter.movie_api.MovieJsonOutput;
import interface_adapter.movie_api.MovieJsonService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsOutputData;
import use_case.search_movie.MovieNotFoundException;
import use_case.search_movie.SearchMovieDataAccessInterface;

/** Unit tests for the native JSON output contract and immutable business data. */
class MovieJsonUnitTest {
  /**
   * Checks behavior with native provider metadata with explicit nulls, nested arrays, and an
   * unrecognized future field.
   *
   * <ul>
   *   <li>Input: native provider metadata with explicit nulls, nested arrays, and an unrecognized
   *       future field.
   *   <li>Action: export selected details and search JSON.
   *   <li>Output: native names and complete nested values survive without invented aliases.
   * </ul>
   */
  @Test
  void nativeNamesNullsNestedArraysAndUnknownProviderFieldsSurvive() {
    final Map<String, Object> source = new LinkedHashMap<>();
    source.put("id", 42);
    source.put("name", "A movie");
    source.put("posterImage", null);
    source.put("genres", List.of("drama"));
    source.put(
        "topicItemStats",
        List.of(Map.of("topicId", 153, "severity", Map.of("levels", List.of("Mild")))));
    source.put("futureField", Map.of("enabled", true));
    final Movie movie = movie(source);
    final MovieJsonOutput json = factory(movie).jsonOutput();
    final JSONObject selected = json.details("42");
    assertEquals("A movie", selected.getString("name"));
    assertEquals(42, selected.getInt("id"));
    assertTrue(selected.has("posterImage"));
    assertTrue(selected.isNull("posterImage"));
    assertFalse(selected.has("title"));
    assertEquals(
        "Mild",
        selected
            .getJSONArray("topicItemStats")
            .getJSONObject(0)
            .getJSONObject("severity")
            .getJSONArray("levels")
            .getString(0));
    assertTrue(selected.getJSONObject("futureField").getBoolean("enabled"));
    assertEquals(
        "A movie", json.search("movie").getJSONArray("items").getJSONObject(0).getString("name"));
  }

  /**
   * Checks behavior with mutable source maps/lists and a previously exported JSON object.
   *
   * <ul>
   *   <li>Input: mutable source maps/lists and a previously exported JSON object.
   *   <li>Action: mutate both the source and first exported result.
   *   <li>Output: later exports and immutable movie snapshots retain their original values.
   * </ul>
   */
  @Test
  void mutationsOfSourceOrExportedJsonCannotChangeFutureResponses() {
    final List<Object> nested = new ArrayList<>(List.of("drama"));
    final Map<String, Object> source =
        new LinkedHashMap<>(Map.of("id", 42, "name", "A movie", "genres", nested));
    final Movie movie = movie(source);
    source.put("name", "Changed");
    nested.clear();
    final MovieJsonOutput output = factory(movie).jsonOutput();
    final JSONObject first = output.details("42");
    first.put("name", "Changed JSON");
    first.getJSONArray("genres").clear();
    assertEquals("A movie", output.details("42").getString("name"));
    assertEquals(1, output.details("42").getJSONArray("genres").length());
    assertThrows(UnsupportedOperationException.class, () -> movie.getApiData().clear());
    assertThrows(
        UnsupportedOperationException.class,
        () -> ((List<?>) movie.getApiData().get("genres")).clear());
  }

  /**
   * Scenario: two consumers request different movie JSON objects through the same output interface.
   *
   * <ul>
   *   <li>Input: overlapping requests whose details callbacks publish different movie identities.
   *   <li>Action: pause the first request after publishing, then publish the second before the
   *       first returns.
   *   <li>Output: each caller receives its own identity and title without shared capture state.
   * </ul>
   */
  @Test
  void concurrentMetadataConsumersReceiveIndependentRequestResults() throws Exception {
    final CountDownLatch firstPublished = new CountDownLatch(1);
    final CountDownLatch secondPublished = new CountDownLatch(1);
    final MovieJsonOutput json =
        new MovieJsonService(
            MovieApiFactory.sampleData()::search,
            output ->
                id -> {
                  if (!"42".equals(id)) {
                    awaitPublication(firstPublished);
                  }
                  output.prepareSuccessView(
                      new MovieDetailsOutputData(
                          new Movie(id, "Movie " + id, 2024, null, List.of(), Double.NaN, null)));
                  if ("42".equals(id)) {
                    firstPublished.countDown();
                    awaitPublication(secondPublished);
                  } else {
                    secondPublished.countDown();
                  }
                });
    final ExecutorService consumers = Executors.newFixedThreadPool(2);
    try {
      final Future<JSONObject> first = consumers.submit(() -> json.details("42"));
      final Future<JSONObject> second = consumers.submit(() -> json.details("43"));
      final JSONObject firstResult = first.get(10, TimeUnit.SECONDS);
      final JSONObject secondResult = second.get(10, TimeUnit.SECONDS);

      assertEquals("42", firstResult.getString("id"));
      assertEquals("Movie 42", firstResult.getString("name"));
      assertEquals("43", secondResult.getString("id"));
      assertEquals("Movie 43", secondResult.getString("name"));
      firstResult.put("name", "Changed by the first consumer");
      assertEquals("Movie 43", secondResult.getString("name"));
    } finally {
      consumers.shutdownNow();
    }
  }

  /**
   * Checks behavior with empty search results and no selected details.
   *
   * <ul>
   *   <li>Input: empty search results and no selected details.
   *   <li>Action: call both JSON output operations.
   *   <li>Output: each missing movie raises the agreed not-found exception.
   * </ul>
   */
  @Test
  void emptySearchThrowsTheAgreedMovieNotFoundException() {
    final MovieJsonOutput json = new MovieApiFactory(search(List.of()), id -> null).jsonOutput();
    assertEquals(
        "movienotfound",
        assertThrows(MovieNotFoundException.class, () -> json.search("missing")).getMessage());
    assertThrows(MovieNotFoundException.class, () -> json.details("42"));
  }

  /**
   * Checks behavior with blank search, null selection, and an offline details provider.
   *
   * <ul>
   *   <li>Input: blank search, null selection, and an offline details provider.
   *   <li>Action: invoke each JSON operation.
   *   <li>Output: validation or service failures remain exceptions rather than fabricated success
   *       objects.
   * </ul>
   */
  @Test
  void invalidAndServiceFailuresDoNotBecomeSuccessJson() {
    final MovieJsonOutput json = factory(movie(Map.of("id", 42, "name", "A movie"))).jsonOutput();
    assertThrows(MovieDataAccessException.class, () -> json.search("   "));
    assertThrows(MovieDataAccessException.class, () -> json.details(null));
    final MovieJsonOutput failing =
        new MovieApiFactory(
                search(List.of()),
                id -> {
                  throw new MovieDataAccessException("offline");
                })
            .jsonOutput();
    assertEquals(
        "offline",
        assertThrows(MovieDataAccessException.class, () -> failing.details("42")).getMessage());
  }

  /**
   * Checks behavior with input boundaries that never call an output method.
   *
   * <ul>
   *   <li>Input: input boundaries that never call an output method.
   *   <li>Action: invoke synchronous JSON search and details.
   *   <li>Output: a clear composition error reports the missing callback.
   * </ul>
   */
  @Test
  void missingSynchronousCallbackIsAnExplicitCompositionError() {
    final MovieJsonService json =
        new MovieJsonService(
            output ->
                new use_case.search_movie.SearchMovieInputBoundary() {
                  @Override
                  public void execute(use_case.search_movie.SearchMovieInputData input) {}

                  @Override
                  public void loadFilterOptions() {}
                },
            output -> id -> {});
    assertThrows(IllegalStateException.class, () -> json.details("42"));
    assertThrows(IllegalStateException.class, () -> json.search("movie"));
  }

  /**
   * Checks behavior with a movie built with the existing seven-argument constructor.
   *
   * <ul>
   *   <li>Input: a movie built with the existing seven-argument constructor.
   *   <li>Action: export details through an injected provider.
   *   <li>Output: legacy metadata and unavailable report state remain compatible with the JSON
   *       output.
   * </ul>
   */
  @Test
  void legacyMovieConstructorRemainsUsableForBothOfflineOutputs() {
    final Movie movie =
        new Movie("tt-1", "Existing sample", 2020, null, null, 7.2, "Existing summary");
    final MovieJsonOutput output = factory(movie).jsonOutput();
    assertEquals("Existing summary", output.details("tt-1").getString("overview"));
    assertEquals("not_requested", movie.getWarningFetchStatus());
    assertEquals(7.2, movie.getVoteAverage());
    assertTrue(output.details("tt-1").isNull("posterImage"));
  }

  private static Movie movie(Map<String, Object> data) {
    return new Movie(
        "42", "A movie", 2020, null, List.of("drama"), Double.NaN, null, data, List.of(), null);
  }

  private static void awaitPublication(CountDownLatch signal) {
    try {
      assertTrue(signal.await(5, TimeUnit.SECONDS), "The other metadata request did not publish.");
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new AssertionError("The metadata fixture was interrupted.", exception);
    }
  }

  private static MovieApiFactory factory(Movie movie) {
    return new MovieApiFactory(search(List.of(movie)), id -> movie);
  }

  private static SearchMovieDataAccessInterface search(List<Movie> movies) {
    return new SearchMovieDataAccessInterface() {
      @Override
      public List<Movie> searchByTitle(String query) {
        return movies;
      }

      @Override
      public List<String> getAvailableGenres() {
        return List.of("drama");
      }
    };
  }
}
