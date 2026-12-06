package use_case.comment_on_warning;

import entity.WarningComment;

/** Reports the result of a comment submission to its presenter. */
public interface CommentOnWarningOutputBoundary {
  /** Presents the newly stored warning comment. */
  void prepareSuccessView(WarningComment comment);

  /** Presents a readable comment validation or persistence failure. */
  void prepareFailView(String message);
}
