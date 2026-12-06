package interface_adapter.analyze;

import java.util.List;
import use_case.save_detections.SaveDetectionsInputBoundary;
import use_case.save_detections.SaveDetectionsInputData;

/** Packages accepted analysis rows for the warning-saving input boundary. */
public class SaveDetectionsController {

  private final SaveDetectionsInputBoundary interactor;

  /** Connects the accepted-row controller to the saving use case. */
  public SaveDetectionsController(SaveDetectionsInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Submits the selected movie and accepted result indexes for persistence. */
  public void execute(String mediaId, List<Integer> acceptedRows) {
    interactor.execute(new SaveDetectionsInputData(mediaId, acceptedRows));
  }
}
