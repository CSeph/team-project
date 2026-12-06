package data_access;

import entity.TriggerDetection;
import use_case.analyze.AnalysisResultsDataAccessInterface;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps the latest analysis in memory for this session.
 */
public class InMemoryAnalysisResultsDataAccessObject implements AnalysisResultsDataAccessInterface {

    private String mediaId;
    private List<TriggerDetection> latest = List.of();
    private final Set<Integer> saved = new HashSet<>();
    private final Map<Integer, String> warningIds = new HashMap<>();

    @Override
    public void saveLatest(String mediaId, List<TriggerDetection> detections) {
        this.mediaId = mediaId;
        latest = List.copyOf(detections);
        saved.clear();
        warningIds.clear();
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

    @Override
    public String getWarningId(int index) {
        return warningIds.get(index);
    }

    @Override
    public void setWarningId(int index, String warningId) {
        warningIds.put(index, warningId);
    }
}
