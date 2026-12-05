package use_case.comment_on_warning;

/** Entry point for submitting a text comment on a warning. */
public interface CommentOnWarningInputBoundary {
    void execute(CommentOnWarningInputData input);
}
