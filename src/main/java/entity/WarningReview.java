package entity;

import java.util.Objects;

/**
 * Stores one user's review of a {@link TriggerWarningEntry}'s timing, description, and severity.
 */
public class WarningReview {
  private final String id;
  private final String warningEntryId;
  private final String reviewerId;
  private TimingReview startTiming;
  private TimingReview endTiming;
  private AccuracyReview descriptionAccuracy;
  private AccuracyReview severityAccuracy;

  /**
   * Creates a warning review with optional per-dimension feedback ratings.
   *
   * @param id unique review identifier
   * @param warningEntryId identifier of the reviewed {@link TriggerWarningEntry}
   * @param reviewerId identifier of the user who submitted this review
   * @param startTiming timing feedback for the start boundary (nullable for untimed warnings)
   * @param endTiming timing feedback for the end boundary (nullable for untimed warnings)
   * @param descriptionAccuracy accuracy feedback for the warning description (nullable)
   * @param severityAccuracy accuracy feedback for the warning severity (nullable)
   */
  public WarningReview(
      String id,
      String warningEntryId,
      String reviewerId,
      TimingReview startTiming,
      TimingReview endTiming,
      AccuracyReview descriptionAccuracy,
      AccuracyReview severityAccuracy) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.warningEntryId =
        Objects.requireNonNull(warningEntryId, "warningEntryId must not be null");
    this.reviewerId = reviewerId == null ? "" : reviewerId;
    this.startTiming = startTiming;
    this.endTiming = endTiming;
    this.descriptionAccuracy = descriptionAccuracy;
    this.severityAccuracy = severityAccuracy;
  }

  /**
   * Returns the unique review identifier.
   *
   * @return review ID
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the identifier of the warning entry this review evaluates.
   *
   * @return target warning entry ID
   */
  public String getWarningEntryId() {
    return warningEntryId;
  }

  /**
   * Returns the identifier of the user who submitted this review.
   *
   * @return reviewer ID
   */
  public String getReviewerId() {
    return reviewerId;
  }

  /**
   * Returns feedback for the start timing, or {@code null} if not reviewed.
   *
   * @return start timing rating, or {@code null}
   */
  public TimingReview getStartTiming() {
    return startTiming;
  }

  /**
   * Updates feedback for the start timing.
   *
   * @param startTiming updated start timing rating
   */
  public void setStartTiming(TimingReview startTiming) {
    this.startTiming = startTiming;
  }

  /**
   * Returns feedback for the end timing, or {@code null} if not reviewed.
   *
   * @return end timing rating, or {@code null}
   */
  public TimingReview getEndTiming() {
    return endTiming;
  }

  /**
   * Updates feedback for the end timing.
   *
   * @param endTiming updated end timing rating
   */
  public void setEndTiming(TimingReview endTiming) {
    this.endTiming = endTiming;
  }

  /**
   * Returns accuracy feedback for the warning description, or {@code null} if not reviewed.
   *
   * @return description accuracy rating, or {@code null}
   */
  public AccuracyReview getDescriptionAccuracy() {
    return descriptionAccuracy;
  }

  /**
   * Updates accuracy feedback for the warning description.
   *
   * @param descriptionAccuracy updated description accuracy rating
   */
  public void setDescriptionAccuracy(AccuracyReview descriptionAccuracy) {
    this.descriptionAccuracy = descriptionAccuracy;
  }

  /**
   * Returns accuracy feedback for the warning severity, or {@code null} if not reviewed.
   *
   * @return severity accuracy rating, or {@code null}
   */
  public AccuracyReview getSeverityAccuracy() {
    return severityAccuracy;
  }

  /**
   * Updates accuracy feedback for the warning severity.
   *
   * @param severityAccuracy updated severity accuracy rating
   */
  public void setSeverityAccuracy(AccuracyReview severityAccuracy) {
    this.severityAccuracy = severityAccuracy;
  }
}
