package use_case.comment_on_warning;

import entity.WarningComment;

/** Storage contract for adding a comment to an existing warning. */
public interface CommentOnWarningDataAccessInterface {
    /** Appends the comment if its warning exists. Returns false for an unknown warning. */
    boolean addCommentIfWarningExists(WarningComment comment);
}
