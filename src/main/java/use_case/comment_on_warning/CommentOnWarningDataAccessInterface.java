package use_case.comment_on_warning;

import entity.WarningComment;

/** Persistence port that appends a comment only while its selected warning exists. */
public interface CommentOnWarningDataAccessInterface {
  /** Appends the comment if its warning exists. Returns false for an unknown warning. */
  boolean addCommentIfWarningExists(WarningComment comment);
}
