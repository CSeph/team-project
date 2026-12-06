package interface_adapter.analyze;

import use_case.save_detections.SaveDetectionsOutputBoundary;

public class SaveDetectionsPresenter implements SaveDetectionsOutputBoundary {

    private final AnalyzeViewModel viewModel;

    public SaveDetectionsPresenter(AnalyzeViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(int savedCount) {
        AnalyzeState state = viewModel.getState();
        if (savedCount == 0) {
            state.setSaveMessage("These warnings are already saved.");
        } else {
            state.setSaveMessage("Saved " + savedCount
                    + " warning(s). They now appear in the movie's community reports.");
        }
        state.setSaveError(false);
        viewModel.notifyStateChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        AnalyzeState state = viewModel.getState();
        state.setSaveMessage(errorMessage);
        state.setSaveError(true);
        viewModel.notifyStateChanged();
    }
}
