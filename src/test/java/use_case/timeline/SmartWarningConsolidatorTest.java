package use_case.timeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.location.UnspecifiedLocation;
import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Unit test specifications for {@link SmartWarningConsolidator}. */
class SmartWarningConsolidatorTest {
  private static final TriggerCategory VIOLENCE = new TriggerCategory("violence", "Violence");

  @Test
  void consolidatesOverlappingEntriesWithZeroReviewsWithoutReviewBias() {
    final SmartWarningConsolidator consolidator = new SmartWarningConsolidator();
    final TriggerWarningEntry first =
        new TriggerWarningEntry(
            "e1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Intense fight in hallway",
            "u1",
            "community",
            List.of());
    final TriggerWarningEntry second =
        new TriggerWarningEntry(
            "e2",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(70_000L, 100_000L),
            "Hallway fight scene",
            "u2",
            "community",
            List.of());

    final List<ConsolidatedTriggerWarning> result =
        consolidator.consolidate(List.of(first, second));
    assertEquals(1, result.size());
    assertTrue(result.get(0).getLocation().isSpecified());
    assertTrue(result.get(0).getConfidenceScore() > 0);
  }

  @Test
  void goodStartTimingReviewMovesWeightedLocationTowardReviewedStart() {
    final TriggerWarningEntry reviewed =
        new TriggerWarningEntry(
            "e1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(1_000L, 5_000L),
            "Hallway fight",
            "u1",
            "community",
            List.of(
                new WarningReview(
                    "r1", "e1", "reviewer", TimingReview.GOOD, null, null, null)));
    final TriggerWarningEntry unreviewed =
        new TriggerWarningEntry(
            "e2",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(3_000L, 5_000L),
            "Hallway fight",
            "u2",
            "community",
            List.of());

    final TimeSpanLocation merged =
        (TimeSpanLocation)
            new WeightedMeanLocationRule()
                .merge(List.of(reviewed, unreviewed), new double[] {0.5, 0.5});

    assertTrue(merged.getStartMillis() > 1_000L);
    assertTrue(merged.getStartMillis() < 2_000L);
    assertEquals(5_000L, merged.getEndMillis());
  }

  @Test
  void separatesUnspecifiedLocationsAndDistantSpans() {
    final SmartWarningConsolidator consolidator = new SmartWarningConsolidator();
    final TriggerWarningEntry timed =
        new TriggerWarningEntry(
            "e1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Car crash",
            "u1",
            "community",
            List.of());
    final TriggerWarningEntry untimed =
        new TriggerWarningEntry(
            "e2",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new UnspecifiedLocation("DoesTheDogDie report"),
            "Car crash occurs",
            "dtdd",
            "doesthedogdie",
            List.of());
    final TriggerWarningEntry later =
        new TriggerWarningEntry(
            "e3",
            "m1",
            VIOLENCE,
            SeverityThreshold.HIGH,
            new TimeSpanLocation(900_000L, 960_000L),
            "Final confrontation",
            "u3",
            "community",
            List.of());

    final List<ConsolidatedTriggerWarning> result =
        consolidator.consolidate(List.of(timed, untimed, later));
    assertEquals(3, result.size());
    assertFalse(result.get(2).getLocation().isSpecified());
  }

  @Test
  void keepsDifferentWarningTypesSeparateEvenAtTheSameTime() {
    final TriggerCategory substanceUse =
        new TriggerCategory("substance_use", "Substance use");
    final TriggerWarningEntry substance =
        new TriggerWarningEntry(
            "substance",
            "m1",
            substanceUse,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(120_000L, 180_000L),
            "A character uses drugs",
            "u1",
            "community",
            List.of());
    final TriggerWarningEntry torture =
        new TriggerWarningEntry(
            "violence",
            "m1",
            VIOLENCE,
            SeverityThreshold.HIGH,
            new TimeSpanLocation(120_000L, 180_000L),
            "A character is tortured",
            "u2",
            "community",
            List.of());

    final List<ConsolidatedTriggerWarning> result =
        new SmartWarningConsolidator().consolidate(List.of(substance, torture));

    assertEquals(2, result.size());
    assertEquals(List.of("substance"), result.get(0).getContributingWarningIds());
    assertEquals(List.of("violence"), result.get(1).getContributingWarningIds());
  }

  @Test
  void singleReviewHasBoundedInfluenceComparedToClusterAgreement() {
    final SmartWarningConsolidator consolidator = new SmartWarningConsolidator();
    final WarningReview negativeSingleReview =
        new WarningReview(
            "r1",
            "e1",
            "reviewer",
            TimingReview.TOO_EARLY,
            TimingReview.TOO_LATE,
            AccuracyReview.INACCURATE,
            AccuracyReview.INACCURATE);
    final TriggerWarningEntry reviewed =
        new TriggerWarningEntry(
            "e1",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(60_000L, 90_000L),
            "Hallway fight",
            "u1",
            "community",
            List.of(negativeSingleReview));
    final TriggerWarningEntry agreeing =
        new TriggerWarningEntry(
            "e2",
            "m1",
            VIOLENCE,
            SeverityThreshold.MEDIUM,
            new TimeSpanLocation(62_000L, 92_000L),
            "Hallway fight scene",
            "u2",
            "community",
            List.of());

    final List<ConsolidatedTriggerWarning> result =
        consolidator.consolidate(List.of(reviewed, agreeing));
    assertEquals(1, result.size());
    assertTrue(
        result.get(0).getConfidenceScore() >= 50,
        "One review should not tank confidence when entries agree closely.");
  }
}
