package use_case.save_detections;

/** Defines the application operation for saving accepted analysis detections. */
public interface SaveDetectionsInputBoundary {

  /** Saves accepted result indexes under their associated movie. */
  void execute(SaveDetectionsInputData inputData);
}
