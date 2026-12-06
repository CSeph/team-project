package movie_api.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.movie.MovieJsonMapper;
import entity.movie.Movie;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests for provider-native mapping and optional community report edge cases. */
class MovieMappingUnitTest {
  private static final String ITEM = "{\"id\":42,\"name\":\"A movie\",\"itemTypeId\":15}";

  /**
   * Checks behavior with a provider item containing only its required identity, name, and type.
   *
   * <ul>
   *   <li>Input: a provider item containing only its required identity, name, and type.
   *   <li>Action: map the search response.
   *   <li>Output: optional metadata remains absent and reports are explicitly not requested.
   * </ul>
   */
  @Test
  void missingOptionalMetadataNeverInventsRatingYearOrDescription() {
    final Movie movie = MovieJsonMapper.fromSearchApi(new JSONObject(ITEM));
    assertEquals(0, movie.getReleaseYear());
    assertTrue(Double.isNaN(movie.getVoteAverage()));
    assertNull(movie.getPosterUrl());
    assertNull(movie.getOverview());
    assertTrue(movie.getGenres().isEmpty());
    assertEquals("not_requested", movie.getWarningFetchStatus());
    assertFalse(movie.getApiData().containsKey("ratings"));
  }

  /**
   * Checks behavior with provider fixtures with invalid identity, title, genre, or year fields.
   *
   * <ul>
   *   <li>Input: provider fixtures with invalid identity, title, genre, or year fields.
   *   <li>Action: map each malformed item.
   *   <li>Output: invalid required data is rejected before reaching the movie entity.
   * </ul>
   *
   * @param json malformed provider item supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"id\":0,\"name\":\"A\"}",
        "{\"id\":-1,\"name\":\"A\"}",
        "{\"id\":1.5,\"name\":\"A\"}",
        "{\"id\":\"42\",\"name\":\"A\"}",
        "{\"id\":42,\"name\":\" \"}",
        "{\"id\":42,\"name\":null}",
        "{\"id\":42,\"name\":\"A\",\"genres\":{}}",
        "{\"id\":42,\"name\":\"A\",\"genres\":[4]}",
        "{\"id\":42,\"name\":\"A\",\"releaseYear\":\"2020\"}",
        "{\"id\":42,\"name\":\"A\",\"releaseYear\":2020.5}"
      })
  void malformedRequiredIdentityOrMetadataIsRejected(String json) {
    assertThrows(RuntimeException.class, () -> MovieJsonMapper.fromSearchApi(new JSONObject(json)));
  }

  /**
   * Checks behavior with a provider object with explicit null year, genre, and poster fields.
   *
   * <ul>
   *   <li>Input: a provider object with explicit null year, genre, and poster fields.
   *   <li>Action: map the search item.
   *   <li>Output: native null fields are retained while typed optional values use unknown defaults.
   * </ul>
   */
  @Test
  void optionalExplicitNullsRemainInTheNativeSnapshot() {
    final JSONObject item =
        new JSONObject(ITEM)
            .put("releaseYear", JSONObject.NULL)
            .put("genres", JSONObject.NULL)
            .put("posterImage", JSONObject.NULL);
    final Movie movie = MovieJsonMapper.fromSearchApi(item);
    assertTrue(movie.getApiData().containsKey("genres"));
    assertNull(movie.getApiData().get("genres"));
    assertEquals(0, movie.getReleaseYear());
  }

  /**
   * Checks behavior with positive timed and untimed reports plus a negative vote.
   *
   * <ul>
   *   <li>Input: positive timed and untimed reports plus a negative vote.
   *   <li>Action: map details and community reports.
   *   <li>Output: timed positive warnings are sorted first and native report data remains
   *       available.
   * </ul>
   */
  @Test
  void validTimestampReportsAreSortedBeforeUnknownTimestamps() {
    final JSONObject item =
        new JSONObject(ITEM)
            .put(
                "topicItemStats",
                new JSONArray()
                    .put(new JSONObject().put("topicId", 153).put("topicName", "a dog dies")));
    final JSONArray reports =
        new JSONArray()
            .put(report(3).put("position1", -1).put("position2", -1).put("position3", -1))
            .put(
                report(2)
                    .put("position1", 1)
                    .put("position2", 2)
                    .put("position3", 3)
                    .put("safePosition1", 1)
                    .put("safePosition2", 3)
                    .put("safePosition3", 4)
                    .put("triggerDescription", "Scene description")
                    .put("severity", 2))
            .put(report(1).put("position1", 0).put("position2", 0).put("position3", 0))
            .put(report(4).put("yes", 0).put("no", 1));
    final Movie movie = MovieJsonMapper.fromApi(item, reports, null);
    assertEquals(
        List.of("1", "2", "3"),
        movie.getWarnings().stream()
            .map(entity.movie.MovieWarning::getId)
            .collect(java.util.stream.Collectors.toList()));
    assertEquals(3_723_000L, movie.getWarnings().get(1).getStartMillis());
    assertEquals(3_784_000L, movie.getWarnings().get(1).getEndMillis());
    assertEquals("a dog dies", movie.getWarnings().get(1).getTopicName());
    assertEquals("Scene description", movie.getWarnings().get(1).getDescription());
    assertEquals(2, movie.getWarnings().get(1).getSeverity());
    assertNull(movie.getWarnings().get(2).getStartMillis());
    assertEquals("available", movie.getWarningFetchStatus());
    assertEquals(4, ((List<?>) movie.getApiData().get("ratings")).size());
  }

  @Test
  void positiveTopicTotalsWithoutDetailedRatingsBecomeUntimedWarnings() {
    final JSONObject item =
        new JSONObject(ITEM)
            .put(
                "topicItemStats",
                new JSONArray()
                    .put(
                        new JSONObject()
                            .put("topicId", 900)
                            .put("topicItemId", 901)
                            .put("topicName", "Spiders")
                            .put("yesSum", 12)
                            .put(
                                "severity",
                                new JSONObject()
                                    .put("counts", new JSONArray().put(1).put(4).put(2))))
                    .put(
                        new JSONObject()
                            .put("topicId", 902)
                            .put("topicName", "Snakes")
                            .put("yesSum", 0)));

    final Movie movie = MovieJsonMapper.fromApi(item, new JSONArray(), null);

    assertEquals(1, movie.getWarnings().size());
    assertEquals("summary-901", movie.getWarnings().get(0).getId());
    assertEquals("ddd:900", movie.getWarnings().get(0).getTopicId());
    assertEquals("Spiders", movie.getWarnings().get(0).getTopicName());
    assertTrue(movie.getWarnings().get(0).getDescription().contains("12 Does the Dog Die users"));
    assertNull(movie.getWarnings().get(0).getStartMillis());
    assertNull(movie.getWarnings().get(0).getEndMillis());
    assertEquals(2, movie.getWarnings().get(0).getSeverity());
  }

  @Test
  void detailedTopicRatingsReplaceAggregateSummaryButOtherTotalsRemainVisible() {
    final JSONObject item =
        new JSONObject(ITEM)
            .put(
                "topicItemStats",
                new JSONArray()
                    .put(
                        new JSONObject()
                            .put("topicId", 153)
                            .put("topicName", "Detailed")
                            .put("yesSum", 8))
                    .put(
                        new JSONObject()
                            .put("topicId", 154)
                            .put("topicName", "Aggregate")
                            .put("yesSum", 3)));
    final Movie movie =
        MovieJsonMapper.fromApi(
            item, new JSONArray().put(report(5).put("triggerDescription", "A scene")), null);

    assertEquals(2, movie.getWarnings().size());
    assertEquals("5", movie.getWarnings().get(0).getId());
    assertEquals("Aggregate", movie.getWarnings().get(1).getTopicName());
    assertTrue(movie.getWarnings().get(1).getId().startsWith("summary-"));
  }

  /**
   * Checks behavior with negative or out-of-range report time components.
   *
   * <ul>
   *   <li>Input: negative or out-of-range report time components.
   *   <li>Action: map each report timestamp.
   *   <li>Output: invalid timing remains unknown rather than creating a false timeline position.
   * </ul>
   *
   * @param component invalid report time component supplied by the fixture
   */
  @ParameterizedTest
  @ValueSource(ints = {-1, 60, 100})
  void impossibleMinuteAndSecondValuesRemainUnknown(int component) {
    final Movie movie =
        MovieJsonMapper.fromApi(
            new JSONObject(ITEM),
            new JSONArray()
                .put(report(1).put("position1", 0).put("position2", component).put("position3", 0)),
            null);
    assertNull(movie.getWarnings().get(0).getStartMillis());
  }

  /**
   * Checks behavior with a report with safe-resume components but no trigger start.
   *
   * <ul>
   *   <li>Input: a report with safe-resume components but no trigger start.
   *   <li>Action: map the report.
   *   <li>Output: safe resume remains unknown while available cue text and fallback topic name are
   *       retained.
   * </ul>
   */
  @Test
  void missingStartNeverCreatesSafeResumeWithoutTriggerTime() {
    final JSONObject rating =
        report(1)
            .put("cueDescription", "A cue")
            .put("safePosition1", 0)
            .put("safePosition2", 1)
            .put("safePosition3", 0);
    final Movie movie =
        MovieJsonMapper.fromApi(new JSONObject(ITEM), new JSONArray().put(rating), null);
    assertNull(movie.getWarnings().get(0).getEndMillis());
    assertEquals("A cue", movie.getWarnings().get(0).getDescription());
    assertEquals("Topic 153", movie.getWarnings().get(0).getTopicName());
  }

  /**
   * Checks behavior with a report whose safe-resume timestamp precedes its start.
   *
   * <ul>
   *   <li>Input: a report whose safe-resume timestamp precedes its start.
   *   <li>Action: map the report.
   *   <li>Output: the impossible resume value is omitted.
   * </ul>
   */
  @Test
  void safeResumeBeforeStartIsDiscarded() {
    final JSONObject rating =
        report(1)
            .put("position1", 0)
            .put("position2", 2)
            .put("position3", 0)
            .put("safePosition1", 0)
            .put("safePosition2", 1)
            .put("safePosition3", 0);
    assertNull(
        MovieJsonMapper.fromApi(new JSONObject(ITEM), new JSONArray().put(rating), null)
            .getWarnings()
            .get(0)
            .getEndMillis());
  }

  /**
   * Checks behavior with a foreign item report or repeated report identity.
   *
   * <ul>
   *   <li>Input: a foreign item report or repeated report identity.
   *   <li>Action: map each details response.
   *   <li>Output: cross-item or duplicate reports are rejected.
   * </ul>
   */
  @Test
  void foreignReportsAndDuplicateReportIdsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            MovieJsonMapper.fromApi(
                new JSONObject(ITEM), new JSONArray().put(report(1).put("itemId", 43)), null));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            MovieJsonMapper.fromApi(
                new JSONObject(ITEM), new JSONArray().put(report(1)).put(report(1)), null));
  }

  /**
   * Checks behavior with the same movie with either failed report retrieval or a successful empty
   * array.
   *
   * <ul>
   *   <li>Input: the same movie with either failed report retrieval or a successful empty array.
   *   <li>Action: map both outcomes.
   *   <li>Output: unavailable reports use null and a failure status while successful emptiness
   *       remains an available empty list.
   * </ul>
   */
  @Test
  void unavailableReportsDifferFromAnEmptySuccessfulResponse() {
    final Movie unavailable =
        MovieJsonMapper.fromApi(new JSONObject(ITEM), new JSONArray(), "Please retry");
    assertEquals("unavailable", unavailable.getWarningFetchStatus());
    assertEquals("Please retry", unavailable.getWarningFetchMessage());
    assertTrue(unavailable.getApiData().containsKey("ratings"));
    assertNull(unavailable.getApiData().get("ratings"));
    final Movie empty = MovieJsonMapper.fromApi(new JSONObject(ITEM), new JSONArray(), null);
    assertEquals(List.of(), empty.getApiData().get("ratings"));
    assertEquals("available", empty.getWarningFetchStatus());
  }

  /**
   * Checks behavior with malformed vote counts and a foreign negative report.
   *
   * <ul>
   *   <li>Input: malformed vote counts and a foreign negative report.
   *   <li>Action: map each ratings response.
   *   <li>Output: invalid content raises an error instead of implying the movie has no triggers.
   * </ul>
   */
  @Test
  void malformedVotesAndForeignNoReportsCannotBeMistakenForNoTriggers() {
    for (Object vote : List.of("1", "bad", -1, 2)) {
      assertThrows(
          RuntimeException.class,
          () ->
              MovieJsonMapper.fromApi(
                  new JSONObject(ITEM), new JSONArray().put(report(1).put("yes", vote)), null));
    }
    assertThrows(
        IllegalArgumentException.class,
        () ->
            MovieJsonMapper.fromApi(
                new JSONObject(ITEM),
                new JSONArray().put(report(1).put("yes", 0).put("itemId", 43)),
                null));
  }

  private static JSONObject report(int id) {
    return new JSONObject().put("id", id).put("itemId", 42).put("topicId", 153).put("yes", 1);
  }
}
