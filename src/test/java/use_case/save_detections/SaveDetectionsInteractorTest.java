package use_case.save_detections;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.TriggerWarning;
import data_access.InMemoryAnalysisResultsDataAccessObject;
import org.junit.jupiter.api.Test;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveDetectionsInteractorTest {

    private final TriggerCategory blood = new TriggerCategory("blood", "Blood");
    private final TriggerCategory spiders = new TriggerCategory("spiders", "Spiders");
    private final List<TriggerDetection> latest = List.of(
            new TriggerDetection(blood, new CaptionSegment(66000, 69500, "There was blood."), "blood", 0.65),
            new TriggerDetection(spiders, new CaptionSegment(70000, 72000, "A spider!"), "spider", 0.65));

    /** Fake storage that records saved warnings. */
    private static class FakeWarnings implements SaveDetectionsDataAccessInterface {
        String userId = "user-1";
        boolean fail;
        int failOnWrite = -1;
        int loseResponseOnWrite = -1;
        int writes;
        final List<String> attemptedIds = new ArrayList<>();
        final List<TriggerWarning> saved = new ArrayList<>();

        @Override
        public String getCurrentUserId() {
            return userId;
        }

        @Override
        public void saveWarning(TriggerWarning warning) {
            writes++;
            attemptedIds.add(warning.getId());
            if (fail || writes == failOnWrite) {
                throw new IllegalStateException("network down");
            }
            // Like the database: an ID that is already stored is not stored again.
            if (saved.stream().noneMatch(existing -> existing.getId().equals(warning.getId()))) {
                saved.add(warning);
            }
            if (writes == loseResponseOnWrite) {
                throw new IllegalStateException("response timed out");
            }
        }
    }

    /** Fake presenter that records what it was told. */
    private static class RecordingPresenter implements SaveDetectionsOutputBoundary {
        Integer savedCount;
        String error;

        @Override
        public void prepareSuccessView(int savedCount) {
            this.savedCount = savedCount;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
        }
    }

    /** Results of analyzing movie-42's subtitles. */
    private AnalysisResultsDataAccessInterface results() {
        AnalysisResultsDataAccessInterface results = new InMemoryAnalysisResultsDataAccessObject();
        results.saveLatest("movie-42", latest);
        return results;
    }

    @Test
    void savesOnlyTheAcceptedDetectionsForTheMovie() {
        FakeWarnings warnings = new FakeWarnings();
        RecordingPresenter presenter = new RecordingPresenter();

        new SaveDetectionsInteractor(results(), warnings, presenter)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));

        assertEquals(1, presenter.savedCount.intValue());
        assertEquals(1, warnings.saved.size());
        TriggerWarning saved = warnings.saved.get(0);
        assertEquals("movie-42", saved.getMediaId());
        assertEquals("user-1", saved.getAuthorId());
        assertEquals(blood, saved.getCategory());
        assertEquals(66, saved.getStartSeconds().intValue());
        assertEquals(70, saved.getEndSeconds().intValue());
    }

    @Test
    void failsWithoutAMovie() {
        RecordingPresenter presenter = new RecordingPresenter();
        new SaveDetectionsInteractor(results(), new FakeWarnings(), presenter)
                .execute(new SaveDetectionsInputData(null, List.of(0)));
        assertTrue(presenter.error.contains("Analyze subtitles"));
    }

    @Test
    void failsWhenNothingIsAccepted() {
        RecordingPresenter presenter = new RecordingPresenter();
        new SaveDetectionsInteractor(results(), new FakeWarnings(), presenter)
                .execute(new SaveDetectionsInputData("movie-42", List.of()));
        assertTrue(presenter.error.contains("Accept at least one"));
    }

    @Test
    void failsWhenNotSignedIn() {
        FakeWarnings warnings = new FakeWarnings();
        warnings.userId = null;
        RecordingPresenter presenter = new RecordingPresenter();
        new SaveDetectionsInteractor(results(), warnings, presenter)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));
        assertTrue(presenter.error.contains("Sign in"));
    }

    @Test
    void reportsAStorageFailure() {
        FakeWarnings warnings = new FakeWarnings();
        warnings.fail = true;
        RecordingPresenter presenter = new RecordingPresenter();
        new SaveDetectionsInteractor(results(), warnings, presenter)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));
        assertTrue(presenter.error.contains("Could not save"));
    }

    @Test
    void neverSavesAnotherMoviesResultsUnderThisMovie() {
        AnalysisResultsDataAccessInterface results = new InMemoryAnalysisResultsDataAccessObject();
        results.saveLatest("movie-a", latest);
        FakeWarnings warnings = new FakeWarnings();
        RecordingPresenter presenter = new RecordingPresenter();

        new SaveDetectionsInteractor(results, warnings, presenter)
                .execute(new SaveDetectionsInputData("movie-b", List.of(0, 1)));

        assertNull(presenter.savedCount);
        assertEquals("Analyze subtitles for this movie before saving.", presenter.error);
        assertTrue(warnings.saved.isEmpty());
    }

    @Test
    void retryAfterAPartialFailureSavesEachWarningExactlyOnce() {
        AnalysisResultsDataAccessInterface results = results();
        FakeWarnings warnings = new FakeWarnings();
        warnings.failOnWrite = 2;

        RecordingPresenter firstAttempt = new RecordingPresenter();
        new SaveDetectionsInteractor(results, warnings, firstAttempt)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));
        assertTrue(firstAttempt.error.contains("Could not save 1 warning(s)"));
        assertEquals(1, warnings.saved.size());

        RecordingPresenter retry = new RecordingPresenter();
        new SaveDetectionsInteractor(results, warnings, retry)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));

        assertNull(retry.error);
        assertEquals(1, retry.savedCount.intValue());
        assertEquals(2, warnings.saved.size());
        assertEquals(blood, warnings.saved.get(0).getCategory());
        assertEquals(spiders, warnings.saved.get(1).getCategory());
        assertEquals("movie-42", warnings.saved.get(1).getMediaId());
    }

    @Test
    void savingTwiceDoesNotDuplicateWarnings() {
        AnalysisResultsDataAccessInterface results = results();
        FakeWarnings warnings = new FakeWarnings();
        RecordingPresenter second = new RecordingPresenter();

        new SaveDetectionsInteractor(results, warnings, new RecordingPresenter())
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));
        new SaveDetectionsInteractor(results, warnings, second)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));

        assertEquals(0, second.savedCount.intValue());
        assertEquals(2, warnings.saved.size());
    }

    @Test
    void aNewAnalysisCanBeSavedAgain() {
        AnalysisResultsDataAccessInterface results = results();
        FakeWarnings warnings = new FakeWarnings();
        new SaveDetectionsInteractor(results, warnings, new RecordingPresenter())
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));

        results.saveLatest("movie-42", latest);
        RecordingPresenter presenter = new RecordingPresenter();
        new SaveDetectionsInteractor(results, warnings, presenter)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));

        assertEquals(1, presenter.savedCount.intValue());
    }

    @Test
    void retryAfterALostResponseReusesTheWarningIdAndSavesItOnce() {
        AnalysisResultsDataAccessInterface results = results();
        FakeWarnings warnings = new FakeWarnings();
        warnings.loseResponseOnWrite = 1;

        RecordingPresenter firstAttempt = new RecordingPresenter();
        new SaveDetectionsInteractor(results, warnings, firstAttempt)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));
        assertTrue(firstAttempt.error.contains("Could not save"));
        assertEquals(1, warnings.saved.size());

        RecordingPresenter retry = new RecordingPresenter();
        new SaveDetectionsInteractor(results, warnings, retry)
                .execute(new SaveDetectionsInputData("movie-42", List.of(0, 1)));

        assertNull(retry.error);
        assertEquals(warnings.attemptedIds.get(0), warnings.attemptedIds.get(1));
        assertEquals(2, warnings.saved.size());
        assertEquals(blood, warnings.saved.get(0).getCategory());
        assertEquals(spiders, warnings.saved.get(1).getCategory());
    }

    @Test
    void aNewAnalysisGetsNewWarningIds() {
        AnalysisResultsDataAccessInterface results = results();
        FakeWarnings warnings = new FakeWarnings();
        new SaveDetectionsInteractor(results, warnings, new RecordingPresenter())
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));

        results.saveLatest("movie-42", latest);
        new SaveDetectionsInteractor(results, warnings, new RecordingPresenter())
                .execute(new SaveDetectionsInputData("movie-42", List.of(0)));

        assertEquals(2, warnings.saved.size());
        assertTrue(!warnings.saved.get(0).getId().equals(warnings.saved.get(1).getId()));
    }
}
