package use_case.account.edit_trigger_profile;

import entity.TriggerCategory;
import entity.TriggerProfile;
import java.util.List;

/**
 * Output Data for the Edit Trigger Profile Use Case.
 */
public class EditTriggerProfileOutputData {
    /** The list of triggers available for the user to select from. */
    private final List<TriggerCategory> availableTriggers;

    /** The user's current or even updated trigger profile. */
    private final TriggerProfile triggerProfile;

    /** The username for this trigger profile. */
    private final String username;

    /**
     * Creates a new output data for the edit trigger profile use case.
     *
     * @param availableTriggers The list of available trigger categories.
     * @param triggerProfile The user's trigger profile.
     * @param username The username associated with the profile.
     */
    public EditTriggerProfileOutputData(List<TriggerCategory> availableTriggers,
                                        TriggerProfile triggerProfile, String username) {
        this.availableTriggers = availableTriggers;
        this.triggerProfile = triggerProfile;
        this.username = username;
    }

    // Getters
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
