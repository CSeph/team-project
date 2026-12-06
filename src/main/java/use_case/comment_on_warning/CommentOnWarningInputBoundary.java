package use_case.comment_on_warning;

/** Input port for submitting a comment about an existing trigger warning. */
public interface CommentOnWarningInputBoundary {
  /**
   * Validates and submits the comment fields supplied by the calling controller.
   *
   * @param input selected warning, author identity, and entered comment text
   */
  void execute(CommentOnWarningInputData input);
}
