package data_access.profile;

import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import use_case.account.edit_trigger_profile.TriggerProfileDataAccessInterface;
import use_case.analyze.SelectedTriggersDataAccessInterface;

import java.util.ArrayList;
import java.util.List;

public class CurrentUserSelectedTriggersDataAccessObject implements SelectedTriggersDataAccessInterface {

    private final TriggerProfileDataAccessInterface profiles;

    public CurrentUserSelectedTriggersDataAccessObject(TriggerProfileDataAccessInterface profiles) {
        this.profiles = profiles;
    }

    @Override
    public List<TriggerCategory> getSelectedTriggers() {
        List<TriggerCategory> selected = new ArrayList<>();
        String username = profiles.getCurrentUsername();
        if (username == null) {
            return selected;
        }

        TriggerProfile profile;
        try {
            profile = profiles.getTriggerProfile(username);
        } catch (IllegalArgumentException e) {
            return selected;
        }
        if (profile == null) {
            return selected;
        }

        for (TriggerPreference preference : profile.getPreferences().values()) {
            if (preference.isSelected()) {
                selected.add(preference.getCategory());
            }
        }
        return selected;
    }
}