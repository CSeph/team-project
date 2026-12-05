package use_case.save_detections;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.TriggerWarning;
import org.junit.jupiter.api.Test;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        final List<TriggerWarning> saved = new ArrayList<>();

        @Override
        public String getCurrentUserId() {
            return userId;
        }

        @Override
        public void saveWarning(TriggerWarning warning) {
            if (fail) {
                throw new IllegalStateException("network down");
            }
            saved.add(warning);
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

    private AnalysisResultsDataAccessInterface results() {
        return new AnalysisResultsDataAccessInterface() {
            @Override
            public void saveLatest(List<TriggerDetection> detections) {
            }

            @Override
            public List<TriggerDetection> getLatest() {
                return latest;
            }
        };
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
}
