package entity.media;

import entity.warning.ConsolidatedTriggerWarning;
import java.util.List;
import java.util.Objects;

/**
 * Holds a media item's cached consolidated warnings along with whether the timeline is stale.
 */
public class MediaTimelineState {
  private final String mediaId;
  private List<ConsolidatedTriggerWarning> warnings;
  private boolean outOfDate;

  /**
   * Creates a timeline cache snapshot for a media item.
   *
   * @param mediaId target media identifier
   * @param warnings cached consolidated trigger warnings
   * @param outOfDate {@code true} when new reports/reviews invalidated the cached timeline
   */
  public MediaTimelineState(
      String mediaId, List<ConsolidatedTriggerWarning> warnings, boolean outOfDate) {
    this.mediaId = Objects.requireNonNull(mediaId, "mediaId must not be null");
    this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
    this.outOfDate = outOfDate;
  }

  /**
   * Returns the identifier of the media item that owns this timeline.
   *
   * @return media ID
   */
  public String getMediaId() {
    return mediaId;
  }

  /**
   * Returns the cached consolidated warnings for this media item.
   *
   * @return immutable list of consolidated warnings
   */
  public List<ConsolidatedTriggerWarning> getWarnings() {
    return warnings;
  }

  /**
   * Replaces the cached consolidated warnings list.
   *
   * @param warnings new consolidated warning list
   */
  public void setWarnings(List<ConsolidatedTriggerWarning> warnings) {
    this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }

  /**
   * Indicates whether the stored consolidated timeline needs recalculation.
   *
   * @return {@code true} if stale; {@code false} if up to date
   */
  public boolean isOutOfDate() {
    return outOfDate;
  }

  /**
   * Updates whether the stored consolidated timeline is out of date.
   *
   * @param outOfDate {@code true} to mark stale; {@code false} once updated
   */
  public void setOutOfDate(boolean outOfDate) {
    this.outOfDate = outOfDate;
  }
}
