package use_case.account.edit_trigger_profile;

/**
 * The output boundary for the Edit Trigger Profile Use Case.
 */
public interface EditTriggerProfileOutputBoundary {
    /**
     * Prepares the success view for the Edit Trigger Profile Use Case.
     * @param outputData the output data.
     */
    void prepareSuccessView(EditTriggerProfileOutputData outputData);

    /**
     * Prepares the saving success view for the Edit Trigger Profile Use Case.
     */
    void prepareSaveSuccessView();

    /**
     * Prepares the failure view for the Edit Trigger Profile Use Case.
     * @param errorMessage the explanation of the failure.
     */
    void prepareFailView(String errorMessage);
}