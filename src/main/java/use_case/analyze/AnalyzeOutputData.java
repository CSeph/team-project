package use_case.analyze;

import entity.CaptionSegment;
import entity.TriggerCategory;
import entity.TriggerDetection;
import entity.WarningResponse;
import java.util.List;
import java.util.Map;

/** Carries immutable detection, preference, caption and movie snapshots to presentation. */
public final class AnalyzeOutputData {

  private final List<TriggerDetection> detections;
  private final Map<TriggerCategory, WarningResponse> warningResponses;
  private final List<CaptionSegment> segments;
  private final String mediaId;

  /** Captures analysis detections, warning responses, playback captions and movie identity. */
  public AnalyzeOutputData(
      List<TriggerDetection> detections,
      Map<TriggerCategory, WarningResponse> warningResponses,
      List<CaptionSegment> segments,
      String mediaId) {
    this.detections = List.copyOf(detections);
    this.warningResponses = Map.copyOf(warningResponses);
    this.segments = List.copyOf(segments);
    this.mediaId = mediaId;
  }

  /** Captures analysis results and playback captions without a movie identity. */
  public AnalyzeOutputData(
      List<TriggerDetection> detections,
      Map<TriggerCategory, WarningResponse> warningResponses,
      List<CaptionSegment> segments) {
    this(detections, warningResponses, segments, null);
  }

  /** Captures analysis results without playback captions or a movie identity. */
  public AnalyzeOutputData(
      List<TriggerDetection> detections, Map<TriggerCategory, WarningResponse> warningResponses) {
    this(detections, warningResponses, List.of());
  }

  /** Captures detections without account warning responses or movie context. */
  public AnalyzeOutputData(List<TriggerDetection> detections) {
    this(detections, Map.of());
  }

  public List<TriggerDetection> getDetections() {
    return detections;
  }

  /** Returns the configured warning response for the supplied trigger category. */
  public WarningResponse getWarningResponse(TriggerCategory category) {
    return warningResponses.get(category);
  }

  /**
   * Returns every caption used to build the playback preview.
   *
   * @return every caption of the file, in order, for the playback preview
   */
  public List<CaptionSegment> getSegments() {
    return segments;
  }

  /**
   * Returns the movie identity associated with these analysis results.
   *
   * @return the movie these results belong to, or null if none was selected
   */
  public String getMediaId() {
    return mediaId;
  }
}
