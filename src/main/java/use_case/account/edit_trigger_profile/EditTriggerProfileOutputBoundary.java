package use_case.account.edit_trigger_profile;

public interface EditTriggerProfileOutputBoundary {
    void prepareSuccessView(EditTriggerProfileOutputData outputData);
    void prepareSaveSuccessView();
    void prepareFailView(String errorMessage);
}
