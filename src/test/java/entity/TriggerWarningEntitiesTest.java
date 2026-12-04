package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.location.PageSpanLocation;
import entity.location.TimeSpanLocation;
import entity.location.UnspecifiedLocation;
import entity.media.Media;
import entity.media.MediaTimelineState;
import entity.movie.Movie;
import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit tests for the unified trigger warning, location, review, and timeline cache entities. */
class TriggerWarningEntitiesTest {
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");

  @Test
  void movieImplementsMediaInterface() {
    final Media media =
        new Movie("m-1", "Test Movie", 2024, null, List.of("Drama"), 8.0, "Overview text");
    assertEquals("m-1", media.getId());
    assertEquals("Test Movie", media.getTitle());
    assertEquals("Overview text", media.getOverview());
    assertEquals(List.of("Drama"), media.getGenres());
  }

  @Test
  void locationsValidateBoundsAndFormatCleanly() {
    final TimeSpanLocation span = new TimeSpanLocation(75_000L, 125_000L);
    assertTrue(span.isSpecified());
    assertEquals("01:15 - 02:05", span.formatLocation());
    assertThrows(IllegalArgumentException.class, () -> new TimeSpanLocation(-1L, 1000L));
    assertThrows(IllegalArgumentException.class, () -> new TimeSpanLocation(5000L, 4000L));

    final PageSpanLocation pages = new PageSpanLocation(12, 18);
    assertTrue(pages.isSpecified());
    assertEquals("pp. 12-18", pages.formatLocation());
    assertThrows(IllegalArgumentException.class, () -> new PageSpanLocation(0, 5));

    final UnspecifiedLocation unspecified = new UnspecifiedLocation();
    assertFalse(unspecified.isSpecified());
    assertEquals("Throughout media (no timestamp)", unspecified.formatLocation());
  }

  @Test
  void triggerWarningEntryAndConsolidatedShareTriggerWarningContract() {
    final WarningReview review =
        new WarningReview(
            "rev-1",
            "entry-1",
            "alice",
            TimingReview.GOOD,
            TimingReview.TOO_LATE,
            AccuracyReview.ACCURATE,
            AccuracyReview.ACCURATE);
    final TriggerWarningEntry entry =
        new TriggerWarningEntry(
            "entry-1",
            "m-1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Loud fight scene",
            "bob",
            "community",
            List.of());
    entry.addReview(review);

    final ConsolidatedTriggerWarning consolidated =
        new ConsolidatedTriggerWarning(
            "cons-1",
            "m-1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            entry.getLocation(),
            entry.getDescription(),
            75,
            List.of(entry.getId()));

    final List<TriggerWarning> warnings = List.of(entry, consolidated);
    assertEquals(2, warnings.size());
    assertEquals(1, entry.getReviews().size());
    assertEquals(75, consolidated.getConfidenceScore());
    assertEquals(List.of("entry-1"), consolidated.getContributingWarningIds());
  }

  @Test
  void mediaTimelineStateTracksOutOfDateFlagAndValidatesConfidence() {
    final ConsolidatedTriggerWarning consolidated =
        new ConsolidatedTriggerWarning(
            "cons-1",
            "m-1",
            VIOLENCE,
            SeverityThreshold.LOW,
            new UnspecifiedLocation(),
            "Brief fight",
            50,
            List.of("e-1"));
    final MediaTimelineState state = new MediaTimelineState("m-1", List.of(consolidated), false);
    assertFalse(state.isOutOfDate());
    state.setOutOfDate(true);
    assertTrue(state.isOutOfDate());

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ConsolidatedTriggerWarning(
                "cons-bad",
                "m-1",
                VIOLENCE,
                SeverityThreshold.LOW,
                new UnspecifiedLocation(),
                "Bad score",
                101,
                List.of()));
  }
}
