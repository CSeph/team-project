package use_case.review_warning;

import entity.review.AccuracyReview;
import entity.review.TimingReview;

/** User ratings for one individual trigger warning report. */
public final class ReviewWarningInputData {
  private final String warningId;
  private final String reviewerId;
  private final TimingReview startTiming;
  private final TimingReview endTiming;
  private final AccuracyReview descriptionAccuracy;
  private final AccuracyReview severityAccuracy;

  /** Creates the review request without changing the selected community report. */
  public ReviewWarningInputData(
      String warningId,
      String reviewerId,
      TimingReview startTiming,
      TimingReview endTiming,
      AccuracyReview descriptionAccuracy,
      AccuracyReview severityAccuracy) {
    this.warningId = warningId;
    this.reviewerId = reviewerId;
    this.startTiming = startTiming;
    this.endTiming = endTiming;
    this.descriptionAccuracy = descriptionAccuracy;
    this.severityAccuracy = severityAccuracy;
  }

  public String getWarningId() {
    return warningId;
  }

  public String getReviewerId() {
    return reviewerId;
  }

  public TimingReview getStartTiming() {
    return startTiming;
  }

  public TimingReview getEndTiming() {
    return endTiming;
  }

  public AccuracyReview getDescriptionAccuracy() {
    return descriptionAccuracy;
  }

  public AccuracyReview getSeverityAccuracy() {
    return severityAccuracy;
  }
}
