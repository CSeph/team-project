package use_case.review_warning;

import entity.review.WarningReview;

/** Persistence boundary for feedback on one user-submitted trigger warning. */
public interface ReviewWarningDataAccessInterface {
  /** Saves or replaces the signed-in user's review of the specified individual report. */
  void saveReview(WarningReview review);
}
