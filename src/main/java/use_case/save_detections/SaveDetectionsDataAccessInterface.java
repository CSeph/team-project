package use_case.save_detections;

import entity.TriggerWarning;

public interface SaveDetectionsDataAccessInterface {

    /**
     * @return the signed-in user's id, or null if nobody is signed in
     */
    String getCurrentUserId();

    void saveWarning(TriggerWarning warning);
}
