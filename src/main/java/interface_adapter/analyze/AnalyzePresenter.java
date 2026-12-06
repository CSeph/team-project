package interface_adapter.analyze;

import entity.CaptionSegment;
import entity.TriggerDetection;
import entity.WarningResponse;
import use_case.analyze.AnalyzeOutputBoundary;
import use_case.analyze.AnalyzeOutputData;

import java.util.ArrayList;
import java.util.List;


public class AnalyzePresenter implements AnalyzeOutputBoundary {

    private final AnalyzeViewModel viewModel;

    public AnalyzePresenter(AnalyzeViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(AnalyzeOutputData outputData) {
        List<DetectionRow> rows = new ArrayList<>();
        for (TriggerDetection d : outputData.getDetections()) {
            rows.add(new DetectionRow(
                    ConsoleAnalyzePresenter.formatTime(d.getSegment().getStartMillis()),
                    ConsoleAnalyzePresenter.formatTime(d.getSegment().getEndMillis()),
                    d.getCategory().getDisplayName(),
                    d.getSegment().getText(),
                    d.getMatchedTerm(),
                    Math.round(d.getConfidence() * 100) + "%",
                    describe(outputData.getWarningResponse(d.getCategory()))));
        }

        AnalyzeState state = viewModel.getState();
        state.setRows(rows);
        state.setAnalyzedMediaId(outputData.getMediaId());
        state.setTimeline(buildTimeline(outputData));
        state.setSaveMessage("");
        state.setError("");
        if (rows.isEmpty()) {
            state.setMessage("No potential triggers were found.");
        } else {
            state.setMessage(rows.size() + " potential trigger(s) found. These are potential, not guaranteed.");
        }
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        AnalyzeState state = viewModel.getState();
        state.setRows(new ArrayList<>());
        state.setAnalyzedMediaId(null);
        state.setTimeline(PlaybackTimeline.empty());
        state.setSaveMessage("");
        state.setMessage("");
        state.setError(errorMessage);
        viewModel.notifyStateChanged();
    }

    static String describe(WarningResponse response) {
        if (response == null) {
            return "Not set";
        }
        switch (response) {
            case SHOW_WARNING:
                return "Show warning";
            case SKIP_CONTENT:
                return "Skip content";
            case MUTE_CONTENT:
                return "Mute content";
            default:
                return response.toString();
        }
    }

    /**
     * Pairs every caption with what to do during it, based on its detections and the user's settings.
     * A detected trigger without a saved setting gets a warning, the safe default.
     */
    static PlaybackTimeline buildTimeline(AnalyzeOutputData outputData) {
        List<TriggerDetection> detections = outputData.getDetections();
        List<PlaybackTimeline.Item> items = new ArrayList<>();
        for (CaptionSegment segment : outputData.getSegments()) {
            List<PlaybackTimeline.Trigger> triggers = new ArrayList<>();
            for (int i = 0; i < detections.size(); i++) {
                TriggerDetection d = detections.get(i);
                if (d.getSegment().equals(segment)) {
                    triggers.add(new PlaybackTimeline.Trigger(i,
                            toAction(outputData.getWarningResponse(d.getCategory())),
                            d.getCategory().getDisplayName()));
                }
            }
            items.add(new PlaybackTimeline.Item(segment.getStartMillis(), segment.getEndMillis(),
                    segment.getText(), triggers));
        }
        return new PlaybackTimeline(items);
    }

    private static PlaybackTimeline.Action toAction(WarningResponse response) {
        if (response == WarningResponse.SKIP_CONTENT) {
            return PlaybackTimeline.Action.SKIP;
        }
        if (response == WarningResponse.MUTE_CONTENT) {
            return PlaybackTimeline.Action.MUTE;
        }
        return PlaybackTimeline.Action.WARN;
    }
}
