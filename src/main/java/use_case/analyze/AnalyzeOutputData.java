package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;

import java.util.List;
import java.util.Map;

public final class AnalyzeOutputData {

    private final List<TriggerDetection> detections;
    private final Map<TriggerCategory, WarningResponse> warningResponses;
    private final List<CaptionSegment> segments;

    public AnalyzeOutputData(List<TriggerDetection> detections,
                             Map<TriggerCategory, WarningResponse> warningResponses,
                             List<CaptionSegment> segments) {
        this.detections = List.copyOf(detections);
        this.warningResponses = Map.copyOf(warningResponses);
        this.segments = List.copyOf(segments);
    }

    public AnalyzeOutputData(List<TriggerDetection> detections,
                             Map<TriggerCategory, WarningResponse> warningResponses) {
        this(detections, warningResponses, List.of());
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

    /**
     * @return every caption of the file, in order, for the playback preview
     */
    public List<CaptionSegment> getSegments() {
        return segments;
    }
}
