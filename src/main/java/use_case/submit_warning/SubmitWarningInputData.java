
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
    private final boolean containsSpoilers;
    private final boolean anonymous;
    private final SeverityThreshold severity;

    public SubmitWarningInputData(
            String mediaId,
            String authorId,
            String categoryName,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity) {
        this(mediaId, authorId, categoryName, startSeconds, endSeconds, description, severity, false);
    }

    public SubmitWarningInputData(
            String mediaId,
            String authorId,
            String categoryName,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity,
            boolean containsSpoilers) {
        this(mediaId, authorId, categoryName, startSeconds, endSeconds, description,
                severity, containsSpoilers, false);
    }

    public SubmitWarningInputData(String mediaId, String authorId, String categoryName,
            Integer startSeconds, Integer endSeconds, String description,
            SeverityThreshold severity, boolean containsSpoilers, boolean anonymous) {
        this.anonymous = anonymous;
        this.mediaId = mediaId;
        this.authorId = authorId;
        this.categoryName = categoryName;
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.description = description;
        this.severity = severity;
        this.containsSpoilers = containsSpoilers;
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

    /** Reports whether the author opted to hide their identity on this warning. */
    public boolean isAnonymous() {
        return anonymous;
    }

    public boolean containsSpoilers() {
        return containsSpoilers;
    }

    public String getDescription() {
        return description;
    }

    public SeverityThreshold getSeverity() {
        return severity;
    }
}
