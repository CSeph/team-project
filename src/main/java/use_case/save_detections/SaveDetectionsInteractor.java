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

        if (!inputData.getMediaId().equals(results.getLatestMediaId())) {
            presenter.prepareFailView("Analyze subtitles for this movie before saving.");
            return;
        }

        List<TriggerDetection> latest = results.getLatest();
        List<Integer> pending = new ArrayList<>();
        for (int index : inputData.getAcceptedIndexes()) {
            if (index < 0 || index >= latest.size()) {
                presenter.prepareFailView("The results changed. Please analyze again.");
                return;
            }
            // Skip ones stored by an earlier attempt, so retrying never saves a warning twice.
            if (!results.isSaved(index) && !pending.contains(index)) {
                pending.add(index);
            }
        }

        int savedNow = 0;
        for (int index : pending) {
            // Reuse the ID from an earlier attempt: if that write reached the database but its response
            // was lost, the retry is recognised as the same warning instead of creating a second one.
            String warningId = results.getWarningId(index);
            if (warningId == null) {
                warningId = UUID.randomUUID().toString();
                results.setWarningId(index, warningId);
            }
            try {
                warnings.saveWarning(toWarning(warningId, latest.get(index), inputData.getMediaId(), userId));
            } catch (RuntimeException e) {
                presenter.prepareFailView("Could not save " + (pending.size() - savedNow)
                        + " warning(s). Press Save again to retry; saved ones won't be duplicated.");
                return;
            }
            results.markSaved(index);
            savedNow++;
        }
        presenter.prepareSuccessView(savedNow);
    }

    private TriggerWarning toWarning(String warningId, TriggerDetection detection, String mediaId,
                                     String userId) {
        return new TriggerWarning(
                warningId,
                mediaId,
                userId,
                detection.getCategory(),
                (int) (detection.getSegment().getStartMillis() / 1000),
                (int) Math.ceil(detection.getSegment().getEndMillis() / 1000.0),
                "Auto-detected from subtitles (matched \"" + detection.getMatchedTerm() + "\").",
                SeverityThreshold.MEDIUM);
    }
}
