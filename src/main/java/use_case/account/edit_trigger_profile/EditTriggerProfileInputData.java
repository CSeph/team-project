package use_case.account.edit_trigger_profile;

import entity.TriggerProfile;

/** The Input Data for the EditTriggerProfile Use Case. */
public class EditTriggerProfileInputData {
  /** The user's current username. */
  private final String currentUsername;

  /** The user's new username inputted. */
  private final String newUsername;

  /** The user's new password inputted. */
  private final String newPassword;

  /** The file path to the user's selected profile picture. */
  private final String selectedProfilePicturePath;

  /** The user's updated trigger profile. */
  private final TriggerProfile triggerProfile;

  /**
   * Creates a new input data for the user's updated account and trigger profile.
   *
   * @param currentUsername The user's current username.
   * @param newUsername The new username inputted by the user.
   * @param newPassword The new password inputted by the user.
   * @param selectedProfilePicturePath The file path to the selected profile picture.
   * @param triggerProfile The updated trigger profile.
   */
  public EditTriggerProfileInputData(
      String currentUsername,
      String newUsername,
      String newPassword,
      String selectedProfilePicturePath,
      TriggerProfile triggerProfile) {
    this.currentUsername = currentUsername;
    this.newUsername = newUsername;
    this.newPassword = newPassword;
    this.selectedProfilePicturePath = selectedProfilePicturePath;
    if (triggerProfile == null) {
      this.triggerProfile = null;
    } else {
      this.triggerProfile = new TriggerProfile(triggerProfile);
    }
  }

  // Getters
  public String getCurrentUsername() {
    return currentUsername;
  }

  public String getNewUsername() {
    return newUsername;
  }

  public String getNewPassword() {
    return newPassword;
  }

  public String getSelectedProfilePicturePath() {
    return selectedProfilePicturePath;
  }

  /**
   * Returns a copy of the current trigger profile.
   *
   * @return A copy of the trigger profile, or null if no profile is set.
   */
  public TriggerProfile getTriggerProfile() {
    if (triggerProfile == null) {
      return null;
    } else {
      return new TriggerProfile(triggerProfile);
    }
  }
}
