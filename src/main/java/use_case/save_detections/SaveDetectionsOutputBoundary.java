package use_case.save_detections;

/** Defines presentation of accepted-detection persistence outcomes. */
public interface SaveDetectionsOutputBoundary {

  /** Presents the number of detections confirmed as saved. */
  void prepareSuccessView(int savedCount);

  /** Presents the reason accepted detections could not be saved. */
  void prepareFailView(String errorMessage);
}
