package interface_adapter.account.settings;

import java.util.Objects;
import interface_adapter.navigation.ViewSwitcher;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputData;

/**
 * The Presenter for the EditTriggerProfile Use Case.
 */
public class EditTriggerProfilePresenter
        implements EditTriggerProfileOutputBoundary {
    private final EditTriggerProfileViewModel viewModel;
    private final ViewSwitcher viewSwitcher;
    private final Runnable refreshProfileOverview;

    public EditTriggerProfilePresenter(
            EditTriggerProfileViewModel viewModel,
            ViewSwitcher viewSwitcher,
            Runnable refreshProfileOverview) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.viewSwitcher = Objects.requireNonNull(viewSwitcher);
        this.refreshProfileOverview =
                Objects.requireNonNull(refreshProfileOverview);
    }

    @Override
    public void prepareSuccessView(EditTriggerProfileOutputData outputData) {
        EditTriggerProfileState state = viewModel.getState();

        state.setAvailableCategories(outputData.getAvailableTriggers());
        state.setTriggerProfile(outputData.getTriggerProfile());
        state.setUsername(outputData.getUsername());
        state.setErrorMessage(null);

        viewModel.notifyStateChanged();
        viewSwitcher.switchTo(EditTriggerProfileViewModel.VIEW_NAME);
    }

    @Override
    public void prepareSaveSuccessView() {
        // Reload the latest data from Supabase.
        refreshProfileOverview.run();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.getState().setErrorMessage(errorMessage);
        viewModel.notifyStateChanged();
    }
}