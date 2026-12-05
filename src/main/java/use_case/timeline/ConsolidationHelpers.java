package use_case.timeline;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.TriggerWarning;
import entity.warning.TriggerWarningEntry;
import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.review.WarningReview;


/** Small static helpers shared by the consolidator and its merge rules.*/
public class ConsolidationHelpers {
    private ConsolidationHelpers() {}

    /** Smoothed review score in (0, 1); 0 reviews gives 0.5.*/
    static double smoothedReview(int good, int total) {
        final double prior = SmartWarningConsolidator.REVIEW_PRIOR_WEIGHT;
        return (good + 0.5 * prior) / (total + prior);
    }

    /** Bounded factor in [0.5, 1.0]; 0 reviews gives 0.75. */
    static double reviewFactor(int good, int total) {
        return 0.5 + 0.5 * smoothedReview(good, total);
    }

    /** Returns {goodChecks, totalChecks} for this entry's start (or end) timing reviews. */
    static int[] timingChecks(TriggerWarningEntry entry, boolean start) {
        int good = 0;
        int total = 0;
        for (WarningReview review : entry.getReviews()) {
            final TimingReview rating = start ? review.getStartTiming() : review.getEndTiming();
            if (rating != null) {
                total++;
                if (rating == TimingReview.GOOD) {
                    good++;
                }
            }
        }
        return new int[] {good, total};
    }

    /** Returns {goodChecks, totalChecks} across all non-null review dimensions on this entry. */
    static int[] reviewChecks(TriggerWarningEntry entry) {
        int good = 0;
        int total = 0;
        for (WarningReview review : entry.getReviews()) {
            final TimingReview start = review.getStartTiming();
            if (start != null) {
                total++;
                if (start == TimingReview.GOOD) {
                    good++;
                }
            }

            final TimingReview end = review.getEndTiming();
            if (end != null) {
                total++;
                if (end == TimingReview.GOOD) {
                    good++;
                }
            }

            final AccuracyReview description = review.getDescriptionAccuracy();
            if (description != null) {
                total++;
                if (description == AccuracyReview.ACCURATE) {
                    good++;
                }
            }

            final AccuracyReview severity = review.getSeverityAccuracy();
            if (severity != null) {
                total++;
                if (severity == AccuracyReview.ACCURATE) {
                    good++;
                }
            }
        }
        return new int[] {good, total};
    }

    static TimeSpanLocation asSpan(TriggerWarning entry) {
        final TriggerLocation location = entry.getLocation();
        if (location instanceof  TimeSpanLocation) {
            return (TimeSpanLocation) location;
        }
        throw new IllegalArgumentException(
                "Expected TimeSpanLocation but found " + location.getClass().getSimpleName());
    }
}
