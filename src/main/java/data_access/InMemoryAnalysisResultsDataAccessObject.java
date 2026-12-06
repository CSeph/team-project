package data_access;

import entity.TriggerDetection;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Keeps the latest analysis in memory for this session.
 */
public class InMemoryAnalysisResultsDataAccessObject implements AnalysisResultsDataAccessInterface {

    private String mediaId;
    private List<TriggerDetection> latest = List.of();
    private final Set<Integer> saved = new HashSet<>();

    @Override
    public void saveLatest(String mediaId, List<TriggerDetection> detections) {
        this.mediaId = mediaId;
        latest = List.copyOf(detections);
        saved.clear();
    }

    @Override
    public List<TriggerDetection> getLatest() {
        return latest;
    }

    @Override
    public String getLatestMediaId() {
        return mediaId;
    }

    @Override
    public void markSaved(int index) {
        saved.add(index);
    }

    @Override
    public boolean isSaved(int index) {
        return saved.contains(index);
    }
}
