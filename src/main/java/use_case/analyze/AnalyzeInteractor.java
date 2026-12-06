package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AnalyzeInteractor implements AnalyzeInputBoundary {

    private final CaptionSource captionSource;
    private final TriggerDetector detector;
    private final AnalyzeOutputBoundary presenter;
    private final SelectedTriggersDataAccessInterface selectedTriggers;
    private final AnalysisResultsDataAccessInterface results;

    public AnalyzeInteractor(CaptionSource captionSource,
                             TriggerDetector detector,
                             AnalyzeOutputBoundary presenter,
                             SelectedTriggersDataAccessInterface selectedTriggers,
                             AnalysisResultsDataAccessInterface results) {
        this.captionSource = captionSource;
        this.detector = detector;
        this.presenter = presenter;
        this.selectedTriggers = selectedTriggers;
        this.results = results;
    }

    public AnalyzeInteractor(CaptionSource captionSource,
                             TriggerDetector detector,
                             AnalyzeOutputBoundary presenter,
                             SelectedTriggersDataAccessInterface selectedTriggers) {
        this(captionSource, detector, presenter, selectedTriggers, new AnalysisResultsDataAccessInterface() {
            @Override
            public void saveLatest(String mediaId, List<TriggerDetection> detections) {
                // results are not kept
            }

            @Override
            public List<TriggerDetection> getLatest() {
                return List.of();
            }

            @Override
            public String getLatestMediaId() {
                return null;
            }

            @Override
            public void markSaved(int index) {
                // results are not kept
            }

            @Override
            public boolean isSaved(int index) {
                return false;
            }

            @Override
            public String getWarningId(int index) {
                return null;
            }

            @Override
            public void setWarningId(int index, String warningId) {
                // results are not kept
            }
        });
    }

    public AnalyzeInteractor(CaptionSource captionSource,
                             TriggerDetector detector,
                             AnalyzeOutputBoundary presenter) {
        this(captionSource, detector, presenter, List::of);
    }

    @Override
    public void execute(AnalyzeInputData inputData) {
        List<CaptionSegment> segments;
        try {
            segments = captionSource.load(inputData.getFilePath());
        } catch (IOException e) {
            presenter.prepareFailView("Could not open the file: " + inputData.getFilePath());
            return;
        } catch (InvalidCaptionFileException e) {
            presenter.prepareFailView("Invalid subtitle file: " + e.getMessage());
            return;
        }

        if (segments.isEmpty()) {
            presenter.prepareFailView("No captions found. Is this an SRT file?");
            return;
        }

        List<TriggerCategory> selected = inputData.getSelectedCategories();
        if (selected.isEmpty()) {
            selected = selectedTriggers.getSelectedTriggers();
        }

        List<TriggerDetection> detections = new ArrayList<>();
        for (TriggerDetection detection : detector.detect(segments)) {
            if (selected.isEmpty() || selected.contains(detection.getCategory())) {
                detections.add(detection);
            }
        }
        detections.sort(Comparator.comparingLong(d -> d.getSegment().getStartMillis()));

        results.saveLatest(inputData.getMediaId(), detections);
        presenter.prepareSuccessView(new AnalyzeOutputData(
                detections, selectedTriggers.getWarningResponses(), segments, inputData.getMediaId()));
    }

}