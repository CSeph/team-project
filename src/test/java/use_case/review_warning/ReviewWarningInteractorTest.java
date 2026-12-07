package use_case.review_warning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.review.AccuracyReview;
import entity.review.TimingReview;
import entity.review.WarningReview;
import org.junit.jupiter.api.Test;

class ReviewWarningInteractorTest {
  @Test
  void savesOnlyTheSelectedIndividualWarningReview() {
    final InMemoryReviews store = new InMemoryReviews();
    final Results output = new Results();
    final ReviewWarningInteractor interactor = new ReviewWarningInteractor(store, output);

    interactor.review(
        new ReviewWarningInputData(
            "report-1",
            "reviewer-1",
            TimingReview.GOOD,
            TimingReview.TOO_LATE,
            AccuracyReview.ACCURATE,
            null));

    assertTrue(output.succeeded);
    assertEquals("report-1", store.saved.getWarningEntryId());
    assertEquals("reviewer-1", store.saved.getReviewerId());
    assertEquals(TimingReview.GOOD, store.saved.getStartTiming());
    assertEquals(TimingReview.TOO_LATE, store.saved.getEndTiming());
    assertEquals(AccuracyReview.ACCURATE, store.saved.getDescriptionAccuracy());
    assertNull(store.saved.getSeverityAccuracy());
  }

  @Test
  void rejectsEmptyRatingsWithoutWriting() {
    final InMemoryReviews store = new InMemoryReviews();
    final Results output = new Results();
    final ReviewWarningInteractor interactor = new ReviewWarningInteractor(store, output);

    interactor.review(new ReviewWarningInputData("report-1", "reviewer-1", null, null, null, null));

    assertFalse(output.succeeded);
    assertTrue(output.failureMessage.contains("at least one rating"));
    assertNull(store.saved);
  }

  private static final class InMemoryReviews implements ReviewWarningDataAccessInterface {
    private WarningReview saved;

    @Override
    public void saveReview(WarningReview review) {
      saved = review;
    }
  }

  private static final class Results implements ReviewWarningOutputBoundary {
    private boolean succeeded;
    private String failureMessage;

    @Override
    public void presentSuccess() {
      succeeded = true;
    }

    @Override
    public void presentFailure(String message) {
      failureMessage = message;
    }
  }
}
