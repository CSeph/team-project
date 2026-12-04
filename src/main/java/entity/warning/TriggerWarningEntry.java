package entity.warning;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TriggerLocation;
import entity.location.UnspecifiedLocation;
import entity.review.WarningReview;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents an individual user- or API-submitted trigger warning report with attached reviews.
 */
public class TriggerWarningEntry implements TriggerWarning {
  private final String id;
  private final String mediaId;
  private final TriggerCategory category;
  private SeverityThreshold severity;
  private TriggerLocation location;
  private String description;
  private final String authorId;
  private final String source;
  private final List<WarningReview> reviews;

  /**
   * Creates an individual trigger warning entry.
   *
   * @param id unique entry identifier
   * @param mediaId target media identifier
   * @param category trigger category
   * @param severity severity level
   * @param location location within the media item
   * @param description human-readable warning description
   * @param authorId author username or provider identifier
   * @param source origin label (for example, {@code "community"} or {@code "doesthedogdie"})
   * @param reviews initial list of reviews attached to this entry
   */
  public TriggerWarningEntry(
      String id,
      String mediaId,
      TriggerCategory category,
      SeverityThreshold severity,
      TriggerLocation location,
      String description,
      String authorId,
      String source,
      List<WarningReview> reviews) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.mediaId = Objects.requireNonNull(mediaId, "mediaId must not be null");
    this.category = Objects.requireNonNull(category, "category must not be null");
    this.severity = Objects.requireNonNull(severity, "severity must not be null");
    this.location = location == null ? new UnspecifiedLocation() : location;
    this.description = description == null ? "" : description;
    this.authorId = authorId == null ? "" : authorId;
    this.source = source == null ? "community" : source;
    this.reviews = reviews == null ? new ArrayList<>() : new ArrayList<>(reviews);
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
   * Updates the severity rating for this entry.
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

  /**
   * Updates the location span for this entry.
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
   * Updates the warning description text.
   *
   * @param description updated description text
   */
  public void setDescription(String description) {
    this.description = description == null ? "" : description;
  }

  /**
   * Returns the author identifier or external source attribution.
   *
   * @return author identifier
   */
  public String getAuthorId() {
    return authorId;
  }

  /**
   * Returns the origin source name (for example, {@code "community"} or {@code "doesthedogdie"}).
   *
   * @return warning source
   */
  public String getSource() {
    return source;
  }

  /**
   * Returns an unmodifiable view of reviews attached to this warning entry.
   *
   * @return list of reviews
   */
  public List<WarningReview> getReviews() {
    return Collections.unmodifiableList(reviews);
  }

  /**
   * Attaches a review to this warning entry.
   *
   * @param review review to add
   */
  public void addReview(WarningReview review) {
    this.reviews.add(Objects.requireNonNull(review, "review must not be null"));
  }
}
