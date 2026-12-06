package use_case.comment_on_warning;

import entity.WarningComment;

/** Validates warning comments, requests persistence, and presents the resulting outcome. */
public final class CommentOnWarningInteractor implements CommentOnWarningInputBoundary {
  private final CommentOnWarningDataAccessInterface dataAccess;
  private final CommentOnWarningOutputBoundary output;

  /**
   * Connects comment validation to persistence and presentation ports.
   *
   * @param dataAccess store that verifies the selected warning before appending its comment
   * @param output presenter that receives the confirmed comment or a failure
   */
  public CommentOnWarningInteractor(
      CommentOnWarningDataAccessInterface dataAccess, CommentOnWarningOutputBoundary output) {
    this.dataAccess = dataAccess;
    this.output = output;
  }

  @Override
  public void execute(CommentOnWarningInputData input) {
    if (input == null) {
      output.prepareFailView("Missing comment data.");
      return;
    }

    final WarningComment comment;
    try {
      comment = new WarningComment(input.getWarningId(), input.getAuthorId(), input.getText());
    } catch (IllegalArgumentException invalidInput) {
      output.prepareFailView(invalidInput.getMessage());
      return;
    }

    final boolean saved;
    try {
      saved = dataAccess.addCommentIfWarningExists(comment);
    } catch (RuntimeException saveError) {
      output.prepareFailView("Unable to save your comment. Please try again.");
      return;
    }
    if (saved) {
      output.prepareSuccessView(comment);
    } else {
      output.prepareFailView("The selected trigger warning no longer exists.");
    }
  }
}
