package use_case.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import java.util.Map;
import java.util.function.Function;

/** Chooses a {@link LocationMergeRule} from a user's self-reported sensitivity. */
public final class SensitivityLocationRules {
    private static final LocationMergeRule WIDE = new WidestSpanLocationRule();
    private static final LocationMergeRule TIGHT = new TightestSpanLocationRule();
    private static final LocationMergeRule AVERAGE = new WeightedMeanLocationRule();

    private SensitivityLocationRules() {}

    /**
     * Picks the merge rule for one sensitivity level.
     *
     * @param sensitivity the user's setting, or null when they have not set one
     * @return widest span for HIGH, tightest span for LOW, weighted mean otherwise
     */
    public static LocationMergeRule forSensitivity(SeverityThreshold sensitivity) {
        if (sensitivity == SeverityThreshold.HIGH) {
            return WIDE;
        }
        if (sensitivity == SeverityThreshold.LOW) {
            return TIGHT;
        }
        return AVERAGE;
    }

    /**
     * Builds a per-category rule lookup from a user's settings.
     *
     * @param settings the user's sensitivity for each trigger category
     * @return a function from category to merge rule; unset categories use the weighted mean
     */
    public static Function<TriggerCategory, LocationMergeRule> fromSettings(
            Map<TriggerCategory, SeverityThreshold> settings) {
        final Map<TriggerCategory, SeverityThreshold> copy = Map.copyOf(settings);
        return category -> forSensitivity(copy.get(category));
    }
}