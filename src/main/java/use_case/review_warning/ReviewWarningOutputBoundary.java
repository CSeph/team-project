package use_case.review_warning;

/** Reports whether an individual warning review was saved. */
public interface ReviewWarningOutputBoundary {
  /** Reports a confirmed write. */
  void presentSuccess();

  /** Reports a rejected or failed write. */
  void presentFailure(String message);
}
