
package entity;

import java.util.Objects;
import java.time.Instant;

/**
 * Represents a trigger warning submitted by a user.
 */
public final class TriggerWarning {

    private final String id;
    private final String mediaId;
    private final String authorId;
    private final String authorName;
    private final boolean anonymous;
    private final Instant createdAt;
    private final Integer moviesReviewed;
    private final Integer likesReceived;
    private final TriggerCategory category;
    private final Integer startSeconds;
    private final Integer endSeconds;
    private final String description;
    // Readers can still see timing, category, and severity while the description is hidden.
    private final boolean containsSpoilers;
    private final SeverityThreshold severity;

    public TriggerWarning(
            String id,
            String mediaId,
            String authorId,
            TriggerCategory category,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity) {
        this(id, mediaId, authorId, category, startSeconds, endSeconds, description, severity, false);
    }

    public TriggerWarning(
            String id,
            String mediaId,
            String authorId,
            TriggerCategory category,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity,
            boolean containsSpoilers) {
        this(id, mediaId, authorId, category, startSeconds, endSeconds, description,
                severity, containsSpoilers, authorId.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                        ? null : authorId);
    }

    public TriggerWarning(
            String id, String mediaId, String authorId, TriggerCategory category,
            Integer startSeconds, Integer endSeconds, String description,
            SeverityThreshold severity, boolean containsSpoilers, String authorName) {
        this(id, mediaId, authorId, category, startSeconds, endSeconds, description, severity,
                containsSpoilers, authorName, false, null, null, null);
    }

    public TriggerWarning(String id, String mediaId, String authorId, TriggerCategory category,
            Integer startSeconds, Integer endSeconds, String description,
            SeverityThreshold severity, boolean containsSpoilers, String authorName,
            boolean anonymous, Instant createdAt, Integer moviesReviewed, Integer likesReceived) {

        if (!isValidTimeRange(startSeconds, endSeconds)) {
            throw new IllegalArgumentException(
                    "Invalid time range");
        }

        this.id = Objects.requireNonNull(id);
        this.mediaId = Objects.requireNonNull(mediaId);
        this.authorId = Objects.requireNonNull(authorId);
        this.anonymous = anonymous;
        this.createdAt = createdAt;
        this.moviesReviewed = moviesReviewed;
        this.likesReceived = likesReceived;
        this.authorName = authorName == null || authorName.isBlank() ? "Unknown user" : authorName;
        this.category = Objects.requireNonNull(category);
        this.description = Objects.requireNonNull(description);
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.severity = Objects.requireNonNull(severity);
        this.containsSpoilers = containsSpoilers;
    }

    /** Timestamps may both be absent for a warning about the entire movie. */
    public static boolean isValidTimeRange(Integer startSeconds, Integer endSeconds) {
        if (startSeconds == null || endSeconds == null) {
            return startSeconds == null && endSeconds == null;
        }
        return startSeconds >= 0 && endSeconds >= startSeconds;
    }

    public String getId() {
        return id;
    }

    public String getMediaId() {
        return mediaId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return anonymous ? "Anonymous" : authorName;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Integer getMoviesReviewed() {
        return anonymous ? null : moviesReviewed;
    }

    public Integer getLikesReceived() {
        return anonymous ? null : likesReceived;
    }

    public TriggerCategory getCategory() {
        return category;
    }

    public Integer getStartSeconds() {
        return startSeconds;
    }

    public Integer getEndSeconds() {
        return endSeconds;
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
