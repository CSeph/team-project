package use_case.comment_on_warning;

import entity.WarningComment;

public interface CommentOnWarningDataAccessInterface {
    /** Appends the comment if its warning exists. Returns false for an unknown warning. */
    boolean addCommentIfWarningExists(WarningComment comment);
}
