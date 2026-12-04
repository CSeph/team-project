package use_case.analyze;

import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;

import java.util.List;
import java.util.Map;

public final class AnalyzeOutputData {

    private final List<TriggerDetection> detections;
    private final Map<TriggerCategory, WarningResponse> warningResponses;

    public AnalyzeOutputData(List<TriggerDetection> detections,
                             Map<TriggerCategory, WarningResponse> warningResponses) {
        this.detections = List.copyOf(detections);
        this.warningResponses = Map.copyOf(warningResponses);
    }

    public AnalyzeOutputData(List<TriggerDetection> detections) {
        this(detections, Map.of());
    }

    public List<TriggerDetection> getDetections() {
        return detections;
    }

    public WarningResponse getWarningResponse(TriggerCategory category) {
        return warningResponses.get(category);
    }
}