package interface_adapter.account.settings;

import entity.TriggerProfile;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputBoundary;
import use_case.account.edit_trigger_profile.EditTriggerProfileInputData;

/** Controller for the EditTriggerProfile Use Case. */
public class EditTriggerProfileController {

  private final EditTriggerProfileInputBoundary interactor;

  /**
   * Connects settings actions from the view to the edit-profile input boundary.
   *
   * @param interactor use case that loads and saves the current account settings
   */
  public EditTriggerProfileController(EditTriggerProfileInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Requests the interactor to load the user's trigger preferences. */
  public void loadPreferences() {
    interactor.loadPreferences();
  }

  /**
   * Requests the interactor to save the user's updated
   * trigger preferences and account information.
   *
   * @param currentUsername the user's current username
   * @param newUsername the requested username
   * @param newPassword the requested password
   * @param selectedProfilePicturePath the selected picture path
   * @param triggerProfile the updated trigger profile
   */
  public void savePreferences(
          String currentUsername,
          String newUsername,
          String newPassword,
          String selectedProfilePicturePath,
          TriggerProfile triggerProfile) {

    EditTriggerProfileInputData inputData =
            new EditTriggerProfileInputData(
                    currentUsername,
                    newUsername,
                    newPassword,
                    selectedProfilePicturePath,
                    triggerProfile);
    interactor.savePreferences(inputData);
  }
}
