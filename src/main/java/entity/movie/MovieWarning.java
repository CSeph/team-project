package entity.movie;

/**
 * Validates optional source times and severity without inventing unavailable values.
 *
 * <ul>
 *   <li>Input: The provider mapper supplies one positive community trigger report.
 *   <li>Action: Validates optional source times and severity without inventing unavailable values.
 *   <li>Output: The movie entity carries this report to metadata and timeline presenters.
 * </ul>
 *
 * <p>SOLID: SRP limits this entity to the invariants of one source report.
 *
 * <p>Pattern: Immutable value object used by the Adapter structure.
 */
public final class MovieWarning {
  private final String id;
  private final String topicId;
  private final String topicName;
  private final String description;
  private final Long startMillis;
  private final Long endMillis;
  private final Integer severity;

  /**
   * Validates report identity and source ranges, retaining unknown locations as null.
   *
   * <ul>
   *   <li>Input: The provider mapper supplies report identifiers, text, and optional
   *       timing/severity.
   *   <li>Action: Validates report identity and source ranges, retaining unknown locations as null.
   *   <li>Output: The mapper receives an immutable report to attach to a movie.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @param id provider identity supplied by the selecting caller
   * @param topicId stable provider trigger identity
   * @param topicName trigger display name
   * @param description source report description
   * @param startMillis source start time, or null when unknown
   * @param endMillis source safe-resume time, or null when unknown
   * @param severity positive source severity, or null when unknown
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

  /**
   * Returns the source report identity without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the source report identity.
   *   <li>Action: Returns the source report identity without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the source report identity.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return source report identity
   */
  public String getId() {
    return id;
  }

  /**
   * Returns the stable trigger identity without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the stable trigger identity.
   *   <li>Action: Returns the stable trigger identity without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the stable trigger identity.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return stable trigger identity
   */
  public String getTopicId() {
    return topicId;
  }

  /**
   * Returns the trigger display name without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the trigger display name.
   *   <li>Action: Returns the trigger display name without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the trigger display name.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return trigger display name
   */
  public String getTopicName() {
    return topicName;
  }

  /**
   * Returns the source report description without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the source report description.
   *   <li>Action: Returns the source report description without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the source report description.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return source report description
   */
  public String getDescription() {
    return description;
  }

  /**
   * Returns the source start time, or null when unknown without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the source start time, or null when unknown.
   *   <li>Action: Returns the source start time, or null when unknown without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the source start time, or null
   *       when unknown.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return source start time, or null when unknown
   */
  public Long getStartMillis() {
    return startMillis;
  }

  /**
   * Returns the source safe-resume time, or null when unknown without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the source safe-resume time, or null when unknown.
   *   <li>Action: Returns the source safe-resume time, or null when unknown without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the source safe-resume time, or
   *       null when unknown.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return source safe-resume time, or null when unknown
   */
  public Long getEndMillis() {
    return endMillis;
  }

  /**
   * Returns the source severity, or null when unknown without performing I/O.
   *
   * <ul>
   *   <li>Input: The constructor has stored the source severity, or null when unknown.
   *   <li>Action: Returns the source severity, or null when unknown without performing I/O.
   *   <li>Output: The calling presenter, view, or use case receive the source severity, or null
   *       when unknown.
   * </ul>
   *
   * <p>SOLID: SRP limits this entity to the invariants of one source report.
   *
   * <p>Pattern: Immutable value object used by the Adapter structure.
   *
   * @return source severity, or null when unknown
   */
  public Integer getSeverity() {
    return severity;
  }
}
