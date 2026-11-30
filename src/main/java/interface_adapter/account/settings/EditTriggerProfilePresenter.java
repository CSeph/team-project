
package interface_adapter.account.settings;

import interface_adapter.navigation.ViewSwitcher;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileOutputData;

public class EditTriggerProfilePresenter
        implements EditTriggerProfileOutputBoundary {

    private final EditTriggerProfileViewModel viewModel;
    private final ViewSwitcher viewSwitcher;

    public EditTriggerProfilePresenter(
            EditTriggerProfileViewModel viewModel,
            ViewSwitcher viewSwitcher) {

        this.viewModel = viewModel;
        this.viewSwitcher = viewSwitcher;
    }

    @Override
    public void prepareSuccessView(EditTriggerProfileOutputData outputData) {

        EditTriggerProfileState state = viewModel.getState();

        state.setAvailableCategories(outputData.getAvailableTriggers());
        state.setTriggerProfile(outputData.getTriggerProfile());

        // Pass the existing username to the view.
        state.setUsername(outputData.getUsername());

        state.setErrorMessage(null);

        viewModel.notifyStateChanged();

        viewSwitcher.switchTo(EditTriggerProfileViewModel.VIEW_NAME);
    }

    @Override
    public void prepareSaveSuccessView() {
        viewSwitcher.switchTo(ProfileOverviewViewModel.VIEW_NAME);
    }

    @Override
    public void prepareFailView(String errorMessage) {

        viewModel.getState().setErrorMessage(errorMessage);
        viewModel.notifyStateChanged();
    }
}
