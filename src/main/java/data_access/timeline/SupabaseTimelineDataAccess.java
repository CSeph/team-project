package data_access.timeline;

import entity.media.MediaTimelineState;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;
import java.util.Objects;
import use_case.timeline.TimelineDataAccess;
import use_case.timeline.TriggerCategoryMapper;

/**
 * Supabase persistence implementation for stored consolidated timelines, raw community trigger
 * entries, and attached warning reviews, optionally combined with DoesTheDogDie report mapping.
 */
public class SupabaseTimelineDataAccess implements TimelineDataAccess {
  private final String supabaseUrl;
  private final String supabaseKey;
  private final TriggerCategoryMapper categoryMapper;

  /**
   * Creates a Supabase timeline data access object.
   *
   * @param supabaseUrl Supabase REST project base URL
   * @param supabaseKey Supabase API key
   * @param categoryMapper mapper translating external provider topics into {@code TriggerCategory}
   */
  public SupabaseTimelineDataAccess(
      String supabaseUrl, String supabaseKey, TriggerCategoryMapper categoryMapper) {
    this.supabaseUrl = Objects.requireNonNull(supabaseUrl, "supabaseUrl must not be null");
    this.supabaseKey = Objects.requireNonNull(supabaseKey, "supabaseKey must not be null");
    this.categoryMapper =
        Objects.requireNonNull(categoryMapper, "categoryMapper must not be null");
  }

  @Override
  public MediaTimelineState getTimeline(String mediaId) {
    // TODO(dao-get-timeline): GET stored timeline state from Supabase (`media_timelines` and
    //   `consolidated_warnings` tables) using supabaseUrl / supabaseKey.
    //   Return null when no timeline exists yet; otherwise return
    //   new MediaTimelineState(mediaId, warnings, outOfDate).
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.getTimeline");
  }

  @Override
  public void saveTimeline(String mediaId, List<ConsolidatedTriggerWarning> warnings) {
    // TODO(dao-save-timeline): Persist updated ConsolidatedTriggerWarning rows for mediaId and
    //   upsert media_timelines.out_of_date = false in Supabase.
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.saveTimeline");
  }

  @Override
  public void markTimelineOutOfDate(String mediaId) {
    // TODO(dao-mark-stale): Upsert media_timelines.out_of_date = true for mediaId in Supabase.
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.markTimelineOutOfDate");
  }

  @Override
  public List<TriggerWarningEntry> getRawWarnings(String mediaId) {
    // TODO(dao-raw-warnings): Fetch community TriggerWarningEntry rows + their WarningReview rows
    //   from Supabase for mediaId, and merge any external MovieWarning records mapped via
    //   categoryMapper into TriggerWarningEntry instances.
    Objects.requireNonNull(supabaseUrl);
    Objects.requireNonNull(supabaseKey);
    Objects.requireNonNull(categoryMapper);
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.getRawWarnings");
  }

  @Override
  public ConsolidatedTriggerWarning getConsolidatedWarning(String warningId) {
    // TODO(dao-get-consolidated): Query Supabase `consolidated_warnings` by id and reconstruct
    //   ConsolidatedTriggerWarning (including TriggerLocation and contributingWarningIds).
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.getConsolidatedWarning");
  }

  @Override
  public List<TriggerWarningEntry> getEntriesByIds(List<String> warningIds) {
    // TODO(dao-entries-by-ids): Handle empty warningIds -> List.of(); otherwise query Supabase
    //   for the matching TriggerWarningEntry rows and their WarningReview rows in order.
    throw new UnsupportedOperationException(
        "TODO: implement SupabaseTimelineDataAccess.getEntriesByIds");
  }
}
