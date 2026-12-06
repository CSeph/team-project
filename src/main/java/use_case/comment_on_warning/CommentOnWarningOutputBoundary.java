package use_case.comment_on_warning;

import entity.WarningComment;

/** Presentation port for confirmed comment submissions and submission failures. */
public interface CommentOnWarningOutputBoundary {
  /**
   * Presents a comment after its persistence has been confirmed.
   *
   * @param comment comment returned by the submission use case
   */
  void prepareSuccessView(WarningComment comment);

  /**
   * Presents validation or storage failure while the caller can preserve the entered text.
   *
   * @param message failure explanation prepared by the use case
   */
  void prepareFailView(String message);
}
