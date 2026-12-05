package use_case.account.edit_trigger_profile;

/**
 * Input Boundary for actions which are related to editing trigger profile.
 */
public interface EditTriggerProfileInputBoundary {
    /**
     * Loads the available trigger categories and the user's existing trigger preferences.
     */
    void loadPreferences();

    /**
     * Saves the user's updated trigger preferences and account information.
     *
     * @param inputData The input data containing the updated account settings and trigger profile.
     */
    void savePreferences(EditTriggerProfileInputData inputData);
}
