package use_case.comment_on_warning;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CommentOnWarningInteractorTest {
    private final TriggerCategory category = new TriggerCategory("violence", "Violence");
    private final InMemoryWarningDataAccessObject dao = new InMemoryWarningDataAccessObject(List.of(category));
    private final CommentOutput output = new CommentOutput();
    private final CommentOnWarningInteractor interactor = new CommentOnWarningInteractor(dao, output);

    private void addWarning(String id) {
        dao.saveWarning(new TriggerWarning(id, "movie", "reporter", category,
                10, 20, "Chase scene", SeverityThreshold.LOW));
    }

    @Test
    void displaysAndStoresCommentsUnderTheSelectedWarningInSubmissionOrder() {
        addWarning("first");
        addWarning("second");

        interactor.execute(new CommentOnWarningInputData("first", "alice", "Lights flash briefly."));
        interactor.execute(new CommentOnWarningInputData("second", "sam", "Drums at the start."));
        interactor.execute(new CommentOnWarningInputData("first", "lee", "The scene ends at 0:20."));

        List<WarningComment> comments = dao.findCommentsByWarningId("first");
        assertEquals(2, comments.size());
        assertEquals("alice", comments.get(0).getAuthorId());
        assertEquals("Lights flash briefly.", comments.get(0).getText());
        assertEquals("lee", comments.get(1).getAuthorId());
        assertEquals("The scene ends at 0:20.", output.saved.getText());
        assertEquals("first", output.saved.getWarningId());
        assertEquals("Drums at the start.", dao.findCommentsByWarningId("second").get(0).getText());
        assertNull(output.error);
    }

    @Test
    void acceptsExactlyTheLimitInUnicodeCodePoints() {
        addWarning("first");
        String text = "🎬".repeat(WarningComment.MAX_TEXT_LENGTH);

        interactor.execute(new CommentOnWarningInputData("first", "lee", text));

        assertEquals(text, dao.findCommentsByWarningId("first").get(0).getText());
        assertNull(output.error);
    }

    static Stream<Arguments> invalidInputs() {
        return Stream.of(
                Arguments.of(null, "Missing comment data."),
                Arguments.of(new CommentOnWarningInputData(" ", "lee", "Text"), "Please select a trigger warning."),
                Arguments.of(new CommentOnWarningInputData("first", null, "Text"), "Please log in to comment."),
                Arguments.of(new CommentOnWarningInputData("first", "lee", null), "Please enter a comment."),
                Arguments.of(new CommentOnWarningInputData("first", "lee", " \n "), "Please enter a comment."),
                Arguments.of(new CommentOnWarningInputData("first", "lee", "a".repeat(WarningComment.MAX_TEXT_LENGTH + 1)),
                        "Comments must be " + WarningComment.MAX_TEXT_LENGTH + " characters or fewer."));
    }

    @ParameterizedTest
    @MethodSource("invalidInputs")
    void reportsInvalidInputWithoutStoringIt(CommentOnWarningInputData input, String message) {
        addWarning("first");

        interactor.execute(input);

        assertEquals(message, output.error);
        assertNull(output.saved);
        assertTrue(dao.findCommentsByWarningId("first").isEmpty());
    }

    @Test
    void cannotAttachACommentToAnUnknownWarning() {
        interactor.execute(new CommentOnWarningInputData("missing", "lee", "It was brief."));

        assertEquals("The selected trigger warning no longer exists.", output.error);
        assertNull(output.saved);
        assertTrue(dao.findCommentsByWarningId("missing").isEmpty());
    }

    @Test
    void aFailedSaveAllowsTheSameDraftToBeResubmitted() {
        addWarning("first");
        CommentOnWarningDataAccessInterface unavailable = comment -> {
            throw new IllegalStateException("Storage unavailable");
        };
        CommentOnWarningInputData draft = new CommentOnWarningInputData("first", "lee", "Text to retry");

        new CommentOnWarningInteractor(unavailable, output).execute(draft);

        assertEquals("Unable to save your comment. Please try again.", output.error);
        assertNull(output.saved);
        assertTrue(dao.findCommentsByWarningId("first").isEmpty());

        interactor.execute(draft);
        assertEquals("Text to retry", dao.findCommentsByWarningId("first").get(0).getText());
    }

    private static final class CommentOutput implements CommentOnWarningOutputBoundary {
        private WarningComment saved;
        private String error;

        @Override
        public void prepareSuccessView(WarningComment comment) {
            saved = comment;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }
}
