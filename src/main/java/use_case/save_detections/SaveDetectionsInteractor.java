package use_case.save_detections;

import entity.SeverityThreshold;
import entity.TriggerDetection;
import entity.TriggerWarning;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Use case: keep the detections the user accepted as trigger warnings for the movie
 * (steps 6 and 7 of Analyze Uploaded Subtitles).
 */
public class SaveDetectionsInteractor implements SaveDetectionsInputBoundary {

    private final AnalysisResultsDataAccessInterface results;
    private final SaveDetectionsDataAccessInterface warnings;
    private final SaveDetectionsOutputBoundary presenter;

    public SaveDetectionsInteractor(AnalysisResultsDataAccessInterface results,
                                    SaveDetectionsDataAccessInterface warnings,
                                    SaveDetectionsOutputBoundary presenter) {
        this.results = results;
        this.warnings = warnings;
        this.presenter = presenter;
    }

    @Override
    public void execute(SaveDetectionsInputData inputData) {
        if (inputData.getMediaId() == null) {
            presenter.prepareFailView(
                    "Open a movie and choose \"Analyze subtitles\" to save warnings for it.");
            return;
        }
        if (inputData.getAcceptedIndexes().isEmpty()) {
            presenter.prepareFailView("Accept at least one trigger first.");
            return;
        }
        String userId = warnings.getCurrentUserId();
        if (userId == null) {
            presenter.prepareFailView("Sign in to save warnings.");
            return;
        }

        List<TriggerDetection> latest = results.getLatest();
        List<TriggerWarning> toSave = new ArrayList<>();
        for (int index : inputData.getAcceptedIndexes()) {
            if (index < 0 || index >= latest.size()) {
                presenter.prepareFailView("The results changed. Please analyze again.");
                return;
            }
            toSave.add(toWarning(latest.get(index), inputData.getMediaId(), userId));
        }

        try {
            for (TriggerWarning warning : toSave) {
                warnings.saveWarning(warning);
            }
        } catch (RuntimeException e) {
            presenter.prepareFailView("Could not save the warnings. Please try again.");
            return;
        }
        presenter.prepareSuccessView(toSave.size());
    }

    private TriggerWarning toWarning(TriggerDetection detection, String mediaId, String userId) {
        return new TriggerWarning(
                UUID.randomUUID().toString(),
                mediaId,
                userId,
                detection.getCategory(),
                (int) (detection.getSegment().getStartMillis() / 1000),
                (int) Math.ceil(detection.getSegment().getEndMillis() / 1000.0),
                "Auto-detected from subtitles (matched \"" + detection.getMatchedTerm() + "\").",
                SeverityThreshold.MEDIUM);
    }
}
