package interface_adapter.analyze;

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
}