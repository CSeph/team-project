package interface_adapter.analyze;

import use_case.save_detections.SaveDetectionsInputBoundary;
import use_case.save_detections.SaveDetectionsInputData;

import java.util.List;

public class SaveDetectionsController {

    private final SaveDetectionsInputBoundary interactor;

    public SaveDetectionsController(SaveDetectionsInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String mediaId, List<Integer> acceptedRows) {
        interactor.execute(new SaveDetectionsInputData(mediaId, acceptedRows));
    }
}
