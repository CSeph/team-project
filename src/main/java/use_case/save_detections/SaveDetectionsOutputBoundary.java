package use_case.save_detections;

public interface SaveDetectionsOutputBoundary {

    void prepareSuccessView(int savedCount);

    void prepareFailView(String errorMessage);
}
