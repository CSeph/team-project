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
