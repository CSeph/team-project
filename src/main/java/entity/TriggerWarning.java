package entity;

import java.time.Instant;
import java.util.Objects;

/** Represents a trigger warning submitted by a user. */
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

  /** Creates a warning whose description is visible without spoiler confirmation. */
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

  /** Creates a warning with a spoiler flag and an inferred author display name. */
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
    this(
        id,
        mediaId,
        authorId,
        category,
        startSeconds,
        endSeconds,
        description,
        severity,
        containsSpoilers,
        authorId.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}") ? null : authorId);
  }

  /** Creates a warning with an explicit author display name and spoiler flag. */
  public TriggerWarning(
      String id,
      String mediaId,
      String authorId,
      TriggerCategory category,
      Integer startSeconds,
      Integer endSeconds,
      String description,
      SeverityThreshold severity,
      boolean containsSpoilers,
      String authorName) {
    this(
        id,
        mediaId,
        authorId,
        category,
        startSeconds,
        endSeconds,
        description,
        severity,
        containsSpoilers,
        authorName,
        false,
        null,
        null,
        null);
  }

  /**
   * Creates a stored or displayed warning with optional display metadata.
   *
   * @param id warning identifier
   * @param mediaId stable identifier from the movie source
   * @param authorId account identifier for storage, or an empty value for a masked read
   * @param category reported trigger category
   * @param startSeconds start time in seconds, or null for an entire-movie warning
   * @param endSeconds end time in seconds, or null for an entire-movie warning
   * @param description description entered by the reporter
   * @param severity reporter-selected severity
   * @param containsSpoilers whether readers must explicitly reveal the description
   * @param authorName display username, or null if unavailable
   * @param anonymous whether the reporter chose to hide their identity
   * @param createdAt submission timestamp, or null for older data without a timestamp
   * @param moviesReviewed distinct movies whose warnings the author has reviewed, if available
   * @param likesReceived likes on the author's named warnings, if available
   * @throws IllegalArgumentException if the timestamps do not form a valid range
   * @throws NullPointerException if a required identifier, category, description, or severity is
   *     null
   */
  public TriggerWarning(
      String id,
      String mediaId,
      String authorId,
      TriggerCategory category,
      Integer startSeconds,
      Integer endSeconds,
      String description,
      SeverityThreshold severity,
      boolean containsSpoilers,
      String authorName,
      boolean anonymous,
      Instant createdAt,
      Integer moviesReviewed,
      Integer likesReceived) {

    if (!isValidTimeRange(startSeconds, endSeconds)) {
      throw new IllegalArgumentException("Invalid time range");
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

  /**
   * Checks whether the timestamps are valid for a warning entity. Both may be null for an
   * entire-movie warning. Otherwise, the start must be nonnegative and the end must be at or after
   * the start. The submission form applies a stricter rule and requires the end to be after the
   * start.
   *
   * @param startSeconds start timestamp in seconds, or null for the entire movie
   * @param endSeconds end timestamp in seconds, or null for the entire movie
   * @return whether the timestamps represent a valid range for a warning entity
   */
  public static boolean isValidTimeRange(Integer startSeconds, Integer endSeconds) {
    if (startSeconds == null || endSeconds == null) {
      return startSeconds == null && endSeconds == null;
    }
    return startSeconds >= 0 && endSeconds >= startSeconds;
  }

  public String getId() {
    return id;
  }

  /** Returns the media identifier supplied by the source, such as a DTDD item ID. */
  public String getMediaId() {
    return mediaId;
  }

  public String getAuthorId() {
    return authorId;
  }

  /** Returns the display username or the anonymous or unavailable label. */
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

  /** Returns the start time in seconds, or null for an entire-movie warning. */
  public Integer getStartSeconds() {
    return startSeconds;
  }

  /** Returns the end time in seconds, or null for an entire-movie warning. */
  public Integer getEndSeconds() {
    return endSeconds;
  }

  /** Reports whether the description must be revealed through spoiler confirmation. */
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
