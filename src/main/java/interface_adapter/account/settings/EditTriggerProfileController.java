package interface_adapter.account.settings;

import use_case.account.edit_trigger_profile.EditTriggerProfileInputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputData;

public class EditTriggerProfileController {

    private final EditTriggerProfileInputBoundary interactor;

    public EditTriggerProfileController(
            EditTriggerProfileInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void loadPreferences() {
        interactor.loadPreferences();
    }
    public void savePreferences(EditTriggerProfileInputData inputData) {
        interactor.savePreferences(inputData);
    }
}