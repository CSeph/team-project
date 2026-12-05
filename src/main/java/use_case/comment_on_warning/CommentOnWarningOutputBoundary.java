package use_case.comment_on_warning;

import entity.WarningComment;

/** Reports the result of a comment submission to its presenter. */
public interface CommentOnWarningOutputBoundary {
    void prepareSuccessView(WarningComment comment);
    void prepareFailView(String message);
}
