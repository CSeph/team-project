package use_case.comment_on_warning;

/** Entry point for submitting a text comment on a warning. */
public interface CommentOnWarningInputBoundary {
  /** Submits the warning identity, author and comment text for validation and storage. */
  void execute(CommentOnWarningInputData input);
}
