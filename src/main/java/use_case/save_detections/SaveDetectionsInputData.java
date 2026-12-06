package use_case.save_detections;

import java.util.List;

/** Carries the selected movie and accepted detection indexes into the saving use case. */
public final class SaveDetectionsInputData {

  private final String mediaId;
  private final List<Integer> acceptedIndexes;

  /**
   * Captures the movie and an immutable snapshot of the accepted result indexes.
   *
   * @param mediaId the movie the subtitles belong to; null if none was chosen
   * @param acceptedIndexes positions (in the latest analysis) of the detections the user accepted
   */
  public SaveDetectionsInputData(String mediaId, List<Integer> acceptedIndexes) {
    this.mediaId = mediaId;
    this.acceptedIndexes = List.copyOf(acceptedIndexes);
  }

  public String getMediaId() {
    return mediaId;
  }

  public List<Integer> getAcceptedIndexes() {
    return acceptedIndexes;
  }
}
