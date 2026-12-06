package entity;

/** A user's comment on a particular trigger warning. */
public final class WarningComment {
  public static final int MAX_TEXT_LENGTH = 1000;

  private final String warningId;
  private final String authorId;
  private final String text;

  /** Creates a warning comment after validating its warning, author, and text constraints. */
  public WarningComment(String warningId, String authorId, String text) {
    if (warningId == null || warningId.isBlank()) {
      throw new IllegalArgumentException("Please select a trigger warning.");
    }
    if (authorId == null || authorId.isBlank()) {
      throw new IllegalArgumentException("Please log in to comment.");
    }
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException("Please enter a comment.");
    }
    if (text.codePointCount(0, text.length()) > MAX_TEXT_LENGTH) {
      throw new IllegalArgumentException(
          "Comments must be " + MAX_TEXT_LENGTH + " characters or fewer.");
    }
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
