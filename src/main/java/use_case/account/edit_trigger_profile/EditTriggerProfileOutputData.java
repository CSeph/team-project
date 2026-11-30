package use_case.account.edit_trigger_profile;

import entity.TriggerCategory;
import entity.TriggerProfile;
import java.util.List;

public class EditTriggerProfileOutputData {
    private final List<TriggerCategory> availableTriggers;
    private final TriggerProfile triggerProfile;
    private final String username;

    public EditTriggerProfileOutputData(List<TriggerCategory> availableTriggers, TriggerProfile triggerProfile, String username) {
        this.availableTriggers = availableTriggers;
        this.triggerProfile = triggerProfile;
        this.username = username;
    }

    public List<TriggerCategory> getAvailableTriggers() {
        return availableTriggers;
    }

    public TriggerProfile getTriggerProfile() {
        return triggerProfile;
    }

    public String getUsername() {
        return username;
    }
}
