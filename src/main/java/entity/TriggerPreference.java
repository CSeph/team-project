package entity;

/**
 * Represents a user's preference for a specific trigger selected.
 */
public final class TriggerPreference {
    /** The trigger category linked to this trigger preference.*/
    private final TriggerCategory category;

    /** The user's preferred sensitivity detection level for this trigger. */
    private final SeverityThreshold severityThreshold;

    /** The user's preferred response to how the application handles the trigger. */
    private final WarningResponse warningResponse;

    /** Indicates whether this trigger is selected. */
    private boolean isSelected;

    /**
     * Creates a new trigger preference with the specified category, severity threshold, and warning response.
     *
     * @param category The category of the trigger.
     * @param severityThreshold The desired severity level.
     * @param warningResponse The warning response action to handle the trigger.
     * @throws IllegalArgumentException if any parameter is null.
     */
    public TriggerPreference(TriggerCategory category, SeverityThreshold severityThreshold, WarningResponse warningResponse) {
        if (category == null) {
            throw new IllegalArgumentException("The trigger category cannot be null.");
        }
        if (warningResponse == null) {
            throw new IllegalArgumentException("The warning response to the trigger is invalid.");
        }
        if (severityThreshold == null) {
            throw new IllegalArgumentException("The severity threshold to the trigger is invalid.");
        }

        this.category = category;
        this.severityThreshold = severityThreshold;
        this.warningResponse = warningResponse;
        this.isSelected = false;
    }

    /**
     * Creates a copy of an existing trigger preference.
     *
     * @param original The original copy of the trigger preference.
     */
    public TriggerPreference(TriggerPreference original) {
        this(original.getCategory(), original.getSeverityThreshold(), original.getWarningResponse());
        if (original.isSelected()) {
            this.selected();
        }
    }

    // Getters
    public TriggerCategory getCategory() {
        return category;
    }

    public SeverityThreshold getSeverityThreshold() {
        return severityThreshold;
    }

    public WarningResponse getWarningResponse() {
        return warningResponse;
    }

    /**
     * Checks whether the trigger is selected.
     * @return true if and only if this trigger is selected. Otherwise, false.
     */
    public boolean isSelected() {
        return isSelected;
    }

    public void selected(){
        isSelected = true;
    }
}