package use_case.account.edit_trigger_profile;

public interface EditTriggerProfileInputBoundary {
    void loadPreferences();
    void savePreferences(EditTriggerProfileInputData inputData);
}
