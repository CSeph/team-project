package use_case.save_detections;

import java.util.List;

public final class SaveDetectionsInputData {

    private final String mediaId;
    private final List<Integer> acceptedIndexes;

    /**
     * @param mediaId         the movie the subtitles belong to; null if none was chosen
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
