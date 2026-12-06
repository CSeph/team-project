package use_case.comment_on_warning;

/** Comment fields supplied by a warning form to the comment-submission use case. */
public final class CommentOnWarningInputData {
  private final String warningId;
  private final String authorId;
  private final String text;

  /**
   * Captures the fields entered for the selected warning.
   *
   * @param warningId warning identity chosen by the user
   * @param authorId identity of the submitting account
   * @param text comment entered by the user
   */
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
