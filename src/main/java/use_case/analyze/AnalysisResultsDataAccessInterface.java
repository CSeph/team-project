package use_case.analyze;

import entity.TriggerDetection;

import java.util.List;

/**
 * Remembers the detections from the most recent analysis, so the user can accept or reject them
 * afterwards.
 */
public interface AnalysisResultsDataAccessInterface {

    void saveLatest(List<TriggerDetection> detections);

    /**
     * @return the detections of the latest analysis, in the order they were shown; empty if none
     */
    List<TriggerDetection> getLatest();
}
