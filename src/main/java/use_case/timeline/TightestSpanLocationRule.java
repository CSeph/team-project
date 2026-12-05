package use_case.timeline;

import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/**
 * The span every report agrees on (latest start to earliest end). If the reports do not share any
 * common time, falls back to the weighted mean.
 */
public final class TightestSpanLocationRule implements LocationMergeRule {
    private final LocationMergeRule fallback = new WeightedMeanLocationRule();

    @Override
    public TriggerLocation merge(List<TriggerWarningEntry> cluster, double[] weights) {
        long start = Long.MIN_VALUE;
        long end = Long.MAX_VALUE;
        for (TriggerWarningEntry entry : cluster) {
            final TimeSpanLocation span = ConsolidationHelpers.asSpan(entry);
            start = Math.max(start, span.getStartMillis());
            end = Math.min(end, span.getEndMillis());
        }
        if (start < end) {
            return new TimeSpanLocation(start, end);
        }
        return fallback.merge(cluster, weights);
    }
}