package interface_adapter.account.settings;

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
   * Requests the interactor to save the user's updated trigger preferences.
   *
   * @param inputData The input data containing the updated account settings and trigger profile.
   */
  public void savePreferences(EditTriggerProfileInputData inputData) {
    interactor.savePreferences(inputData);
  }
}
