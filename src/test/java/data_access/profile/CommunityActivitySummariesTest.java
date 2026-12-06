package data_access.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.movie.Movie;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CommunityActivitySummariesTest {

  private static final Instant MONDAY = Instant.parse("2026-12-01T10:00:00Z");
  private static final Instant TUESDAY = Instant.parse("2026-12-02T10:00:00Z");

  @Test
  void signedOutUserHasNoActivity() {
    final CommunityActivitySummaries summaries =
        new CommunityActivitySummaries(() -> null, username -> List.of());

    assertTrue(summaries.forUser("seph").isEmpty());
  }

  @Test
  void mergesWarningsAndReviewsNewestFirstAndNamesSavedMovies() {
    final CommunityActivitySummaries summaries =
        new CommunityActivitySummaries(
            () ->
                source(
                    List.of(new CommunityActivity(MONDAY, "1", "Added a Blood warning at 0:52")),
                    List.of(new CommunityActivity(TUESDAY, "2", "Reviewed a warning: accurate"))),
            username -> List.of(new Movie("1", "Arrival", 2016, null, List.of(), 7.9, null)));

    assertEquals(
        List.of(
            "Movie #2: Reviewed a warning: accurate",
            "Arrival (2016): Added a Blood warning at 0:52"),
        summaries.forUser("seph"));
  }

  @Test
  void stillShowsWarningsWhenReviewsCannotBeLoaded() {
    final MyCommunityActivitySource reviewsMissing =
        new MyCommunityActivitySource() {
          @Override
          public List<CommunityActivity> findMyWarnings() {
            return List.of(new CommunityActivity(MONDAY, "1", "Added a Blood warning"));
          }

          @Override
          public List<CommunityActivity> findMyReviews() {
            throw new IllegalStateException("function community_my_warning_reviews not found");
          }
        };
    final CommunityActivitySummaries summaries =
        new CommunityActivitySummaries(() -> reviewsMissing, username -> List.of());

    assertEquals(List.of("Movie #1: Added a Blood warning"), summaries.forUser("seph"));
  }

  @Test
  void savedMoviesFailureFallsBackToMovieIds() {
    final CommunityActivitySummaries summaries =
        new CommunityActivitySummaries(
            () -> source(List.of(new CommunityActivity(MONDAY, "7", "Added a warning")), List.of()),
            username -> {
              throw new IllegalStateException("offline");
            });

    assertEquals(List.of("Movie #7: Added a warning"), summaries.forUser("seph"));
  }

  @Test
  void colonInTitleCannotBreakTheMovieNoteSplit() {
    assertEquals(
        "Star Wars - Episode IV",
        CommunityActivitySummaries.movieName(Map.of("3", "Star Wars: Episode IV"), "3"));
  }

  private static MyCommunityActivitySource source(
      List<CommunityActivity> warnings, List<CommunityActivity> reviews) {
    return new MyCommunityActivitySource() {
      @Override
      public List<CommunityActivity> findMyWarnings() {
        return warnings;
      }

      @Override
      public List<CommunityActivity> findMyReviews() {
        return reviews;
      }
    };
  }
}
