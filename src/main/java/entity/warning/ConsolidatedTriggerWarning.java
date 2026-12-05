package entity.warning;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TriggerLocation;
import entity.location.UnspecifiedLocation;
import java.util.List;
import java.util.Objects;

/**
 * Represents an algorithm-generated trigger warning combining one or more
 * {@link TriggerWarningEntry} reports.
 */
public class ConsolidatedTriggerWarning implements TriggerWarning {
  private static final int MIN_CONFIDENCE = 0;
  private static final int MAX_CONFIDENCE = 100;
  private final String id;
  private final String mediaId;
  private final TriggerCategory category;
  private final TriggerLocation tightestLocation;
  private final TriggerLocation widestLocation;
  private final TriggerLocation averageLocation;
  private SeverityThreshold severity;
  private TriggerLocation location;
  private String description;
  private int confidenceScore;
  private final List<String> contributingWarningIds;

  /**
   * Creates a consolidated trigger warning produced from one cluster of raw entries.
   *
   * @param id unique consolidated warning identifier
   * @param mediaId target media identifier
   * @param category trigger category
   * @param severity weighted severity rating
   * @param location weighted or consensus location
   * @param description representative warning description
   * @param confidenceScore confidence percentage in {@code [0, 100]}
   * @param contributingWarningIds IDs of raw entries that were combined into this warning
   */
  public ConsolidatedTriggerWarning(
      String id,
      String mediaId,
      TriggerCategory category,
      SeverityThreshold severity,
      TriggerLocation location,
      String description,
      int confidenceScore,
      List<String> contributingWarningIds) {
    this(
        id,
        mediaId,
        category,
        severity,
        location,
        location,
        location,
        description,
        confidenceScore,
        contributingWarningIds);
  }

  /**
   * Creates a consolidated warning with all supported location estimates.
   *
   * @param id unique consolidated warning identifier
   * @param mediaId target media identifier
   * @param category trigger category
   * @param severity weighted severity rating
   * @param tightestLocation location shared by the reports when possible
   * @param widestLocation full span covered by all reports
   * @param averageLocation weighted average of the report locations
   * @param description representative warning description
   * @param confidenceScore confidence percentage in {@code [0, 100]}
   * @param contributingWarningIds IDs of raw entries combined into this warning
   */
  public ConsolidatedTriggerWarning(
      String id,
      String mediaId,
      TriggerCategory category,
      SeverityThreshold severity,
      TriggerLocation tightestLocation,
      TriggerLocation widestLocation,
      TriggerLocation averageLocation,
      String description,
      int confidenceScore,
      List<String> contributingWarningIds) {
    if (confidenceScore < MIN_CONFIDENCE || confidenceScore > MAX_CONFIDENCE) {
      throw new IllegalArgumentException("confidenceScore must be between 0 and 100.");
    }
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.mediaId = Objects.requireNonNull(mediaId, "mediaId must not be null");
    this.category = Objects.requireNonNull(category, "category must not be null");
    this.severity = Objects.requireNonNull(severity, "severity must not be null");
    this.tightestLocation =
        tightestLocation == null ? new UnspecifiedLocation() : tightestLocation;
    this.widestLocation = widestLocation == null ? new UnspecifiedLocation() : widestLocation;
    this.averageLocation = averageLocation == null ? new UnspecifiedLocation() : averageLocation;
    this.location = this.averageLocation;
    this.description = description == null ? "" : description;
    this.confidenceScore = confidenceScore;
    this.contributingWarningIds =
        contributingWarningIds == null ? List.of() : List.copyOf(contributingWarningIds);
  }

  @Override
  public String getId() {
    return id;
  }

  @Override
  public String getMediaId() {
    return mediaId;
  }

  @Override
  public TriggerCategory getCategory() {
    return category;
  }

  @Override
  public SeverityThreshold getSeverity() {
    return severity;
  }

  /**
   * Updates the consolidated severity rating.
   *
   * @param severity updated severity rating
   */
  public void setSeverity(SeverityThreshold severity) {
    this.severity = Objects.requireNonNull(severity, "severity must not be null");
  }

  @Override
  public TriggerLocation getLocation() {
    return location;
  }

  /** Returns the stored location estimate selected by the user's bound preference. */
  public TriggerLocation getLocation(LocationBound bound) {
    if (bound == null) {
      return averageLocation;
    }
    switch (bound) {
      case TIGHTEST:
        return tightestLocation;
      case WIDEST:
        return widestLocation;
      default:
        return averageLocation;
    }
  }

  /** Selects which stored estimate the timeline should display for this user. */
  public void setLocationBound(LocationBound bound) {
    location = getLocation(bound);
  }

  /**
   * Updates the consolidated trigger location.
   *
   * @param location updated trigger location
   */
  public void setLocation(TriggerLocation location) {
    this.location = Objects.requireNonNull(location, "location must not be null");
  }

  @Override
  public String getDescription() {
    return description;
  }

  /**
   * Updates the representative description text.
   *
   * @param description updated description text
   */
  public void setDescription(String description) {
    this.description = description == null ? "" : description;
  }

  /**
   * Returns the confidence percentage score in {@code [0, 100]}.
   *
   * @return confidence percentage
   */
  public int getConfidenceScore() {
    return confidenceScore;
  }

  /**
   * Updates the confidence percentage score in {@code [0, 100]}.
   *
   * @param confidenceScore confidence percentage in {@code [0, 100]}
   */
  public void setConfidenceScore(int confidenceScore) {
    if (confidenceScore < MIN_CONFIDENCE || confidenceScore > MAX_CONFIDENCE) {
      throw new IllegalArgumentException("confidenceScore must be between 0 and 100.");
    }
    this.confidenceScore = confidenceScore;
  }

  /**
   * Returns the immutable list of contributing raw entry IDs.
   *
   * @return contributing {@link TriggerWarningEntry} IDs
   */
  public List<String> getContributingWarningIds() {
    return contributingWarningIds;
  }
}
