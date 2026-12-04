package entity;

import java.util.Objects;

/**
 * Represents a trigger warning submitted by a user for a particular media.
 */
public final class TriggerWarning {
    /** The UUID of the trigger warning. */
    private final String id;

    /** The UUID of the media associated with the trigger warning. */
    private final String mediaId;

    /** The UUID of the User who submitted the trigger warning. */
    private final String authorId;

    /** The category that the trigger content being reported falls under. */
    private final TriggerCategory category;

    /** The starting time of the triggered content (in seconds). */
    private final Integer startSeconds;

    /** The ending time of the triggered content (in seconds). */
    private final Integer endSeconds;

    /** A description explaining the triggered scene. */
    private final String description;

    /** The severity threshold associated with the trigger warning. */
    private final SeverityThreshold severity;

    /**
     * Constructs a TriggerWarning with the given information below.
     *
     * @param id UUID of the warning from Supabase.
     * @param mediaId UUID of the media from Supabase.
     * @param authorId UUID of the user submitting the warning from Supabase.
     * @param category TriggerCategory of the content.
     * @param startSeconds The start timestamp (in seconds).
     * @param endSeconds The ending timestamp (in seconds).
     * @param description The explanation of the triggered scene.
     * @param severity The SeverityThreshold of the trigger.
     *
     * @throws IllegalArgumentException If the time range is invalid.
     * @throws NullPointerException If a required value is null.
     */
    public TriggerWarning(
            String id,
            String mediaId,
            String authorId,
            TriggerCategory category,
            Integer startSeconds,
            Integer endSeconds,
            String description,
            SeverityThreshold severity) {

        if (!isValidTimeRange(startSeconds, endSeconds)) {
            throw new IllegalArgumentException(
                    "Invalid time range");
        }

        this.id = Objects.requireNonNull(id);
        this.mediaId = Objects.requireNonNull(mediaId);
        this.authorId = Objects.requireNonNull(authorId);
        this.category = Objects.requireNonNull(category);
        this.description = Objects.requireNonNull(description);
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.severity = Objects.requireNonNull(severity);
    }

    /** Checks whether the timestamps provided are a valid time range of the media.
     * Both timestamps may both be null for a warning that applies to the entire media.
     * Otherwise, both must be provided with the start time being less than the end time.
     *
     * @param startSeconds The starting time of the warning in seconds.
     * @param endSeconds The ending time of the warning in seconds.
     * @return True if and only if the time range is valid. Otherwise, false.
     */
    public static boolean isValidTimeRange(Integer startSeconds, Integer endSeconds) {
        if (startSeconds == null || endSeconds == null) {
            return startSeconds == null && endSeconds == null;
        }
        return startSeconds >= 0 && endSeconds >= startSeconds;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getMediaId() {
        return mediaId;
    }

    public String getAuthorId() {
        return authorId;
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

    public String getDescription() {
        return description;
    }

    public SeverityThreshold getSeverity() {
        return severity;
    }
}
