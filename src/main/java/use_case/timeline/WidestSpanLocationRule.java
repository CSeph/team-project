package use_case.timeline;

import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/** Earliest start to latest end across all reports: the most cautious span. */
public class WidestSpanLocationRule implements LocationMergeRule {
    @Override
    public TriggerLocation merge(List<TriggerWarningEntry> cluster, double[] weights) {
        long start = Long.MAX_VALUE;
        long end = Long.MIN_VALUE;

        for (TriggerWarningEntry entry : cluster) {
            final TimeSpanLocation span = ConsolidationHelpers.asSpan(entry);
            start = Math.min(start, span.getStartMillis());
            end = Math.max(end, span.getEndMillis());
        }

        return new TimeSpanLocation(start, end);
    }
}
