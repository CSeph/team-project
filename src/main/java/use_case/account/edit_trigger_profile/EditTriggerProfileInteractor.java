package use_case.account.edit_trigger_profile;

import entity.TriggerCategory;
import entity.TriggerProfile;
import entity.TriggerPreference;

import java.util.List;
import java.util.Map;

/**
 * The Edit Trigger Profile Interactor.
 */
public class EditTriggerProfileInteractor implements EditTriggerProfileInputBoundary {
    /** Gives access to operating user edits to trigger profile. */
    private final TriggerProfileDataAccessInterface dataAccess;

    /** Handles the success and failure result of editing trigger profile. */
    private final EditTriggerProfileOutputBoundary presenter;

    /**
     * Creates a new edit trigger profile interactor with the required data access and presentation dependencies.
     *
     * @param dataAccess The interface for user editing trigger profile.
     * @param presenter The interface for presenting editing trigger profile results.
     */
    public EditTriggerProfileInteractor(TriggerProfileDataAccessInterface dataAccess, EditTriggerProfileOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void loadPreferences() {
        String username = dataAccess.getCurrentUsername();

        if (username == null) {
            presenter.prepareFailView("You must be logged in.");
            return;
        }

        List<TriggerCategory> availableTriggers = dataAccess.getAvailableTriggerCategories();
        TriggerProfile triggerProfile = new TriggerProfile(dataAccess.getTriggerProfile(username));

        EditTriggerProfileOutputData outputData =
                new EditTriggerProfileOutputData(availableTriggers, triggerProfile, username);
        presenter.prepareSuccessView(outputData);
    }

    @Override
    public void savePreferences(EditTriggerProfileInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("Invalid account settings.");
            return;
        }

        String currentUsername = dataAccess.getCurrentUsername();
        if (currentUsername == null) {
            presenter.prepareFailView("You must be logged in.");
            return;
        }

        if (inputData.getCurrentUsername() == null
                || !currentUsername.equals(inputData.getCurrentUsername())) {
            presenter.prepareFailView("Your account session is invalid. Please try again.");
            return;
        }

        String newUsername = inputData.getNewUsername();
        if (newUsername == null || newUsername.trim().isEmpty()) {
            presenter.prepareFailView("Username cannot be empty.");
            return;
        }

        String newPassword = inputData.getNewPassword();

        TriggerProfile triggerProfile = inputData.getTriggerProfile();

        if (triggerProfile == null) {
            presenter.prepareFailView("Trigger preferences are invalid.");
            return;
        }

        Map<TriggerCategory, TriggerPreference> preferences = triggerProfile.getPreferences();

        for (TriggerPreference preference : preferences.values()) {
            if (preference.isSelected()) {
                if (preference.getSeverityThreshold() == null) {
                    presenter.prepareFailView("Please select a severity threshold.");
                    return;
                }
                if (preference.getWarningResponse() == null) {
                    presenter.prepareFailView("Please select a warning response.");
                    return;
                }
            }
        }

        try {
            dataAccess.saveAccountSettings(currentUsername, newUsername.trim(),
                    newPassword, inputData.getSelectedProfilePicturePath(), triggerProfile);
            presenter.prepareSaveSuccessView();
        }
        catch (TriggerProfileDataAccessException exception) {
            presenter.prepareFailView(exception.getMessage());
        }
    }
}
