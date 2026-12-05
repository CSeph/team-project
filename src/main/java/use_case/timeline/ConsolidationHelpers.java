package use_case.timeline;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.TriggerWarning;
import entity.warning.TriggerWarningEntry;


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
        // TODO: count GOOD vs. all non-null startTiming/endTiming checks once WarningReview is known.
        return new int[] {0, 0};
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
