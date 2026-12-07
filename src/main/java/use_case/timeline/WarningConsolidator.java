package use_case.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/**
 * Strategy interface for combining overlapping or duplicate {@link TriggerWarningEntry} reports
 * into consolidated timeline warnings with confidence scores.
 */
public interface WarningConsolidator {
  /**
   * Consolidates raw trigger warning entries into deduplicated {@link ConsolidatedTriggerWarning}
   * items.
   *
   * @param entries raw trigger warning entries (with optional attached reviews)
   * @return consolidated warnings sorted for timeline presentation
   */
  List<ConsolidatedTriggerWarning> consolidate(List<TriggerWarningEntry> entries);
}
