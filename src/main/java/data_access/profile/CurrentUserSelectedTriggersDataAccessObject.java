package data_access.profile;

import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.analyze.SelectedTriggersDataAccessInterface;

/** Adapts the active account preference port into selected Analyze categories and responses. */
public class CurrentUserSelectedTriggersDataAccessObject
    implements SelectedTriggersDataAccessInterface {

  private final TriggerProfileDataAccessInterface profiles;

  /** Selects the profile port supplying the active account preferences. */
  public CurrentUserSelectedTriggersDataAccessObject(TriggerProfileDataAccessInterface profiles) {
    this.profiles = profiles;
  }

  @Override
  public List<TriggerCategory> getSelectedTriggers() {
    return new ArrayList<>(getWarningResponses().keySet());
  }

  @Override
  public Map<TriggerCategory, WarningResponse> getWarningResponses() {
    Map<TriggerCategory, WarningResponse> responses = new LinkedHashMap<>();
    TriggerProfile profile = currentProfile();
    if (profile == null) {
      return responses;
    }

    for (TriggerPreference preference : profile.getPreferences().values()) {
      if (preference.isSelected()) {
        responses.put(preference.getCategory(), preference.getWarningResponse());
      }
    }
    return responses;
  }

  private TriggerProfile currentProfile() {
    String username = profiles.getCurrentUsername();
    if (username == null) {
      return null;
    }
    try {
      return profiles.getTriggerProfile(username);
    } catch (RuntimeException e) {
      // Unknown user, expired session or a storage/network failure:
      // analyze without the user's preferences instead of failing.
      return null;
    }
  }
}
