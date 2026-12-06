package use_case.comment_on_warning;

/** Identifies the warning, commenter, and text for a comment submission. */
public final class CommentOnWarningInputData {
  private final String warningId;
  private final String authorId;
  private final String text;

  /** Captures the warning identity, author and proposed comment text. */
  public CommentOnWarningInputData(String warningId, String authorId, String text) {
    this.warningId = warningId;
    this.authorId = authorId;
    this.text = text;
  }

  public String getWarningId() {
    return warningId;
  }

  public String getAuthorId() {
    return authorId;
  }

  public String getText() {
    return text;
  }
}
