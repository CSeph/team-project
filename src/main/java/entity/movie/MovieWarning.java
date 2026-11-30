package entity.movie;

/** A provider report that a teammate's timeline can display without inferring missing locations. */
public final class MovieWarning {
  private final String id;
  private final String topicId;
  private final String topicName;
  private final String description;
  private final Long startMillis;
  private final Long endMillis;
  private final Integer severity;

  /**
   * Stores a source warning, retaining unknown time and severity as null.
   *
   * @param id source report identifier
   * @param topicId stable trigger identifier, using ddd:&lt;id&gt; for DoesTheDogDie topics
   * @param topicName available trigger display name
   * @param description source description
   * @param startMillis optional start time relative to the movie
   * @param endMillis optional end or safe-resume time; requires a start
   * @param severity optional one-based source severity index
   */
  public MovieWarning(
      String id,
      String topicId,
      String topicName,
      String description,
      Long startMillis,
      Long endMillis,
      Integer severity) {
    if (id == null || id.isBlank() || topicId == null || topicId.isBlank()) {
      throw new IllegalArgumentException("A warning requires report and trigger identifiers.");
    }
    if (startMillis != null && startMillis < 0
        || endMillis != null && (startMillis == null || endMillis < startMillis)
        || severity != null && severity < 1) {
      throw new IllegalArgumentException("Invalid source warning time or severity.");
    }
    this.id = id;
    this.topicId = topicId;
    this.topicName = topicName == null ? "" : topicName;
    this.description = description == null ? "" : description;
    this.startMillis = startMillis;
    this.endMillis = endMillis;
    this.severity = severity;
  }

  public String getId() {
    return id;
  }

  public String getTopicId() {
    return topicId;
  }

  public String getTopicName() {
    return topicName;
  }

  public String getDescription() {
    return description;
  }

  public Long getStartMillis() {
    return startMillis;
  }

  public Long getEndMillis() {
    return endMillis;
  }

  public Integer getSeverity() {
    return severity;
  }
}
