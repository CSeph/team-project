package use_case.timeline;

import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/** Weighted mean of starts and ends, favouring reports with good timing reviews. */
public class WeightedMeanLocationRule implements LocationMergeRule{
    @Override
    public TriggerLocation merge(List<TriggerWarningEntry> cluster, double[] weights) {
        final long start = weightedMean(cluster, weights, true);
        final long end = Math.max(start, weightedMean(cluster, weights, false));
        return new TimeSpanLocation(start, end);
    }

    private static long weightedMean(
            List<TriggerWarningEntry> cluster, double[] weights, boolean useStart) {
        double sum = 0.0;
        double totalWeight = 0.0;
        for (int i = 0; i < cluster.size(); i++) {
            final TriggerWarningEntry entry = cluster.get(i);
            final TimeSpanLocation span = ConsolidationHelpers.asSpan(entry);
            final int[] checks = ConsolidationHelpers.timingChecks(entry, useStart);
            final double weight = weights[i] * ConsolidationHelpers.reviewFactor(checks[0], checks[1]);
            final long time = useStart ? span.getStartMillis() : span.getEndMillis();
            sum += weight * time;
            totalWeight += weight;
        }
        return Math.round(sum / totalWeight);
    }
}
