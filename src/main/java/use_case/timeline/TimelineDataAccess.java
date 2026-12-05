package use_case.timeline;

import entity.media.MediaTimelineState;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/**
 * Persistence boundary for reading and saving consolidated timelines, raw trigger warning entries,
 * and attached reviews.
 */
public interface TimelineDataAccess {
  /**
   * Loads the stored timeline snapshot (including its {@code outOfDate} flag) for a media item, or
   * {@code null} when no consolidated timeline has been saved yet.
   *
   * @param mediaId target media identifier
   * @return stored timeline state, or {@code null} if none stored
   */
  MediaTimelineState getTimeline(String mediaId);

  /**
   * Saves the consolidated timeline for a media item and clears its {@code outOfDate} flag.
   *
   * @param mediaId target media identifier
   * @param warnings newly consolidated warnings to persist
   */
  void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings);

  /**
   * Marks the stored timeline for a media item as out of date so the next load recalculates it.
   *
   * @param mediaId target media identifier
   */
  void markTimelineOutOfDate(String mediaId);

  /**
   * Loads all raw {@link TriggerWarningEntry} reports (including attached reviews) for a media
   * item.
   *
   * @param mediaId target media identifier
   * @return raw warning entries from community database and external APIs
   */
  List<TriggerWarningEntry> getRawWarnings(String mediaId);

  /**
   * Loads one stored {@link ConsolidatedTriggerWarning} by identifier for detail inspection.
   *
   * @param warningId consolidated warning identifier
   * @return matching consolidated warning, or {@code null} when missing
   */
  ConsolidatedTriggerWarning getConsolidatedWarning(String warningId);

  /**
   * Loads the individual {@link TriggerWarningEntry} reports referenced by a consolidated warning.
   *
   * @param mediaId media item whose raw reports should be loaded
   * @param warningIds contributing entry identifiers
   * @return matching raw warning entries in stable order
   */
  List<TriggerWarningEntry> getEntriesByIds(String mediaId, List<String> warningIds);
}
