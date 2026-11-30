package movie_api.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.movie.Movie;
import entity.movie.MovieWarning;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.mainpage_overview.MovieDataAccessException;
import use_case.movie_details.MovieDetailsInteractor;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;
import use_case.search_movie.MovieNotFoundException;

/** Unit tests for selected movie validation, retrieval, failure routing, and warning values. */
class MovieDetailsUnitTest {
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\t\n"})
  void missingIdentityDoesNotCallTheProvider(String id) {
    final AtomicInteger calls = new AtomicInteger();
    final Capture output = new Capture();
    new MovieDetailsInteractor(
            selected -> {
              calls.incrementAndGet();
              return movie("42");
            },
            output)
        .execute(id);
    assertEquals(0, calls.get());
    assertEquals("invalidid", output.code);
    assertNull(output.success);
  }

  @Test
  void successUsesTheTrimmedIdentityAndReturnsTheImmutableMovie() {
    final Capture output = new Capture();
    final Movie selected = movie("42");
    new MovieDetailsInteractor(
            id -> {
              assertEquals("42", id);
              return selected;
            },
            output)
        .execute(" 42 ");
    assertSame(selected, output.success.getMovie());
    assertNull(output.failure);
  }

  @Test
  void notFoundAndServiceFailuresHaveDifferentMachineCodes() {
    final Capture missing = new Capture();
    new MovieDetailsInteractor(
            id -> {
              throw new MovieNotFoundException();
            },
            missing)
        .execute("42");
    assertEquals("movienotfound", missing.code);
    final Capture failed = new Capture();
    new MovieDetailsInteractor(
            id -> {
              throw new MovieDataAccessException("retry later");
            },
            failed)
        .execute("42");
    assertEquals("serviceunavailable", failed.code);
    assertEquals("retry later", failed.failure);
  }

  @Test
  void mismatchedIdentityIsNotPublishedAsTheSelectedMovie() {
    final Capture output = new Capture();
    new MovieDetailsInteractor(id -> movie("43"), output).execute("42");
    assertEquals("invalidresponse", output.code);
    assertNull(output.success);
  }

  @Test
  void nullMovieIsTreatedAsNotFound() {
    final Capture output = new Capture();
    new MovieDetailsInteractor(id -> null, output).execute("42");
    assertEquals("movienotfound", output.code);
  }

  @Test
  void missingWarningTimestampAndSeverityRemainUnknown() {
    final MovieWarning warning = new MovieWarning("1", "ddd:153", null, null, null, null, null);
    assertNull(warning.getStartMillis());
    assertNull(warning.getEndMillis());
    assertNull(warning.getSeverity());
    assertEquals("", warning.getDescription());
  }

  @Test
  void impossibleWarningIntervalsAndIdentitiesAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new MovieWarning("", "ddd:153", "", "", null, null, null));
    assertThrows(
        IllegalArgumentException.class, () -> new MovieWarning("1", "", "", "", null, null, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new MovieWarning("1", "ddd:153", "", "", -1L, null, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new MovieWarning("1", "ddd:153", "", "", null, 1L, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new MovieWarning("1", "ddd:153", "", "", 2L, 1L, null));
    assertThrows(
        IllegalArgumentException.class, () -> new MovieWarning("1", "ddd:153", "", "", 0L, 0L, 0));
  }

  private static Movie movie(String id) {
    return new Movie(id, "A movie", 2020, null, List.of(), Double.NaN, null);
  }

  private static final class Capture implements MovieDetailsOutputBoundary {
    private MovieDetailsOutputData success;
    private String failure;
    private String code;

    @Override
    public void prepareSuccessView(MovieDetailsOutputData data) {
      success = data;
    }

    @Override
    public void prepareFailView(String message) {
      failure = message;
    }

    @Override
    public void prepareFailure(String errorCode, String message) {
      code = errorCode;
      failure = message;
    }
  }
}
