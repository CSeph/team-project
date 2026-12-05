package use_case.comment_on_warning;

import entity.WarningComment;

public final class CommentOnWarningInteractor implements CommentOnWarningInputBoundary {
    private final CommentOnWarningDataAccessInterface dataAccess;
    private final CommentOnWarningOutputBoundary output;

    public CommentOnWarningInteractor(CommentOnWarningDataAccessInterface dataAccess,
                                      CommentOnWarningOutputBoundary output) {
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

        // Save only while the target warning still exists.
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
