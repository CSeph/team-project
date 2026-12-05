package data_access;

import entity.TriggerDetection;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.List;

/**
 * Keeps the latest analysis in memory for this session.
 */
public class InMemoryAnalysisResultsDataAccessObject implements AnalysisResultsDataAccessInterface {

    private List<TriggerDetection> latest = List.of();

    @Override
    public void saveLatest(List<TriggerDetection> detections) {
        latest = List.copyOf(detections);
    }

    @Override
    public List<TriggerDetection> getLatest() {
        return latest;
    }
}
