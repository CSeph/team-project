package use_case.submit_warning;

import data_access.trigger_warning.InMemoryWarningDataAccessObject;
import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class SubmitWarningInteractorTest {
    private final TriggerCategory category = new TriggerCategory("violence", "Violence");
    private final RecordingPresenter presenter = new RecordingPresenter();

    @ParameterizedTest
    @EnumSource(SeverityThreshold.class)
    void savesSubmittedSeverity(SeverityThreshold severity) {
        InMemoryWarningDataAccessObject dao = new InMemoryWarningDataAccessObject(List.of(category));
        SubmitWarningInteractor interactor = new SubmitWarningInteractor(dao, presenter);
        SubmitWarningInputData input = new SubmitWarningInputData(
                "movie001", "user001", "violence", 600, 720, "A fight scene", severity);

        interactor.execute(input);

        assertTrue(presenter.errors.isEmpty());
        assertEquals(1, presenter.successes.size());
        SubmitWarningOutputData success = presenter.successes.get(0);
        assertFalse(success.getConfirmation().isBlank());
        TriggerWarning warning = dao.findWarningById(success.getWarningId()).orElseThrow();
        assertEquals("movie001", warning.getMediaId());
        assertEquals("user001", warning.getAuthorId());
        assertEquals(category, warning.getCategory());
        assertEquals(600, warning.getStartSeconds());
        assertEquals(720, warning.getEndSeconds());
        assertEquals("A fight scene", warning.getDescription());
        assertSame(severity, warning.getSeverity());
    }

    @ParameterizedTest
    @CsvSource({
        ", user001, violence, 0, 1, Scene, Media ID and author ID are required.",
        "movie001, ' ', violence, 0, 1, Scene, Media ID and author ID are required.",
        "movie001, user001, ' ', 0, 1, Scene, Please select a trigger category.",
        "movie001, user001, violence, 0, 1, '', Description cannot be empty.",
        "movie001, user001, violence, -1, 1, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, 1, 1, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, , , Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, 1, 86400, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, 2, 1, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, , 1, Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59.",
        "movie001, user001, violence, 0, , Scene, Start time must be earlier than end time. Use 00:00:00–23:59:59."
    })
    void rejectsInvalidFieldsBeforeSaving(String mediaId, String authorId, String categoryName,
                                          Integer start, Integer end, String description, String expectedError) {
        assertInvalidInput(new SubmitWarningInputData(mediaId, authorId, categoryName, start, end,
                description, SeverityThreshold.MEDIUM), expectedError);
    }

    @Test
    void rejectsMissingInput() {
        assertInvalidInput(null, "Missing input data.");
    }

    @Test
    void rejectsMissingSeverity() {
        assertInvalidInput(new SubmitWarningInputData("movie001", "user001", "violence",
                0, 1, "A fight scene", null), "Please select a severity level.");
    }

    private void assertInvalidInput(SubmitWarningInputData input, String expectedError) {
        SubmitWarningDataAccessInterface unusedRepository = new SubmitWarningDataAccessInterface() {
            @Override
            public Optional<TriggerCategory> findCategoryByName(String categoryName) {
                return fail("An invalid submission should not start a category lookup.");
            }

            @Override
            public void saveWarning(TriggerWarning warning) {
                fail("An invalid submission should not save a warning.");
            }
        };

        new SubmitWarningInteractor(unusedRepository, presenter).execute(input);

        presenter.assertFailure(expectedError);
    }

    @Test
    void rejectsUnknownCategoryWithoutSaving() {
        SubmitWarningDataAccessInterface emptyRepository = new SubmitWarningDataAccessInterface() {
            @Override
            public Optional<TriggerCategory> findCategoryByName(String categoryName) {
                return Optional.empty();
            }

            @Override
            public void saveWarning(TriggerWarning warning) {
                fail("A warning with an unknown category should not be saved.");
            }
        };
        SubmitWarningInputData input = new SubmitWarningInputData(
                "movie001", "user001", "unknown", 0, 1, "A fight scene", SeverityThreshold.LOW);

        new SubmitWarningInteractor(emptyRepository, presenter).execute(input);

        presenter.assertFailure("Trigger category does not exist.");
    }

    @Test
    void reportsFailedSaveWithoutConfirmingSubmission() {
        SubmitWarningDataAccessInterface failingRepository = new SubmitWarningDataAccessInterface() {
            @Override
            public Optional<TriggerCategory> findCategoryByName(String categoryName) {
                return Optional.of(category);
            }

            @Override
            public void saveWarning(TriggerWarning warning) {
                throw new IllegalStateException("Storage unavailable");
            }
        };
        SubmitWarningInputData input = new SubmitWarningInputData(
                "movie001", "user001", "violence", 0, 1, "A fight scene", SeverityThreshold.LOW);

        new SubmitWarningInteractor(failingRepository, presenter).execute(input);

        presenter.assertFailure("Unable to submit trigger warning.");
    }

    private static final class RecordingPresenter implements SubmitWarningOutputBoundary {
        private final List<SubmitWarningOutputData> successes = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        @Override
        public void prepareSuccessView(SubmitWarningOutputData outputData) {
            successes.add(outputData);
        }

        @Override
        public void prepareFailView(String errorMessage) {
            errors.add(errorMessage);
        }

        private void assertFailure(String expectedError) {
            assertTrue(successes.isEmpty());
            assertEquals(List.of(expectedError), errors);
        }
    }
}
