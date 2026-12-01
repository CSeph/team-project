
package use_case.submit_warning;

import entity.SeverityThreshold;

/**
 * Input data for submitting a community trigger warning.
 */
public final class SubmitWarningInputData {

    private final String mediaId;
    private final String authorId;
    private final String categoryName;
    private final Integer startSeconds;
    private final Integer endSeconds;
    private final String description;
    private final SeverityThreshold severity;

    public SubmitWarningInputData(
            String mediaId,
            String authorId,
            String categoryName,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity) {

        this.mediaId = mediaId;
        this.authorId = authorId;
        this.categoryName = categoryName;
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.description = description;
        this.severity = severity;
    }

    public String getMediaId() {
        return mediaId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public Integer getStartSeconds() {
        return startSeconds;
    }

    public Integer getEndSeconds() {
        return endSeconds;
    }

    public String getDescription() {
        return description;
    }

    public SeverityThreshold getSeverity() {
        return severity;
    }
}
