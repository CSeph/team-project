package use_case.review_warning;

/** Input boundary for reviewing an individual user-submitted warning. */
public interface ReviewWarningInputBoundary {
  /** Records one review of a community report. */
  void review(ReviewWarningInputData inputData);
}
