package use_case.save_detections;

import entity.TriggerWarning;

public interface SaveDetectionsDataAccessInterface {

    /**
     * @return the signed-in user's id, or null if nobody is signed in
     */
    String getCurrentUserId();

    /**
     * Stores the warning. Saving a warning whose ID is already stored must count as success and
     * must not create a second copy, so a retry after a lost response is safe.
     *
     * @param warning the warning to store
     */
    void saveWarning(TriggerWarning warning);
}
