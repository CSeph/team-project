package use_case.comment_on_warning;

import entity.WarningComment;

public interface CommentOnWarningOutputBoundary {
    void prepareSuccessView(WarningComment comment);
    void prepareFailView(String message);
}
