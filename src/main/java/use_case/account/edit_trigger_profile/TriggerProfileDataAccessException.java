package use_case.account.edit_trigger_profile;

/**
 * Represents a Trigger Profile exception when related ata cannot be accessed, saved, or updated.
 */
public class TriggerProfileDataAccessException extends Exception {
    /**
     * Creates a new Trigger Profile data access exception.
     * @param message The details describing the error.
     */
    public TriggerProfileDataAccessException(String message) {
        super(message);
    }
}
