package use_case.timeline;

import entity.location.TriggerLocation;
import entity.warning.TriggerWarningEntry;
import java.util.List;


/**
 * Decides how the locations of one cluster of raw reports are merged into a single location.
 *
 * <p>Callers guarantee that {@code cluster} is non-empty, that every entry has a specified
 * location, and that {@code weights} has one entry per report (same order) and sums to 1.
 * </p>
 */
public interface LocationMergeRule {
    /**
     * Merges the locations of a cluster into one location.
     *
     * @param cluster raw reports that describe the same event
     * @param weights normalised weight of each report, aligned with {@code cluster}
     * @return the merged location
     */
    TriggerLocation merge(List<TriggerWarningEntry> cluster, double[] weights);
}
