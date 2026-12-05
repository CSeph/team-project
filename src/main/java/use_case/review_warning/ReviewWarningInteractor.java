package use_case.review_warning;

import entity.review.WarningReview;
import java.util.Objects;
import java.util.UUID;

/** Validates and persists a user's review of one individual community warning. */
public final class ReviewWarningInteractor implements ReviewWarningInputBoundary {
  private final ReviewWarningDataAccessInterface dataAccess;
  private final ReviewWarningOutputBoundary output;

  /** Connects review persistence to its outcome presenter. */
  public ReviewWarningInteractor(
      ReviewWarningDataAccessInterface dataAccess, ReviewWarningOutputBoundary output) {
    this.dataAccess = Objects.requireNonNull(dataAccess);
    this.output = Objects.requireNonNull(output);
  }

  @Override
  public void review(ReviewWarningInputData input) {
    if (input == null
        || blank(input.getWarningId())
        || blank(input.getReviewerId())
        || (input.getStartTiming() == null
            && input.getEndTiming() == null
            && input.getDescriptionAccuracy() == null
            && input.getSeverityAccuracy() == null)) {
      output.presentFailure("Choose at least one rating before submitting the review.");
      return;
    }
    try {
      dataAccess.saveReview(
          new WarningReview(
              UUID.randomUUID().toString(),
              input.getWarningId(),
              input.getReviewerId(),
              input.getStartTiming(),
              input.getEndTiming(),
              input.getDescriptionAccuracy(),
              input.getSeverityAccuracy()));
      output.presentSuccess();
    } catch (RuntimeException exception) {
      output.presentFailure("The review could not be saved. Please try again.");
    }
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }
}
