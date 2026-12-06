package use_case.submit_warning;

import entity.SeverityThreshold;

/** Input data for submitting a community trigger warning. */
public final class SubmitWarningInputData {

  private final String mediaId;
  private final String authorId;
  private final String categoryName;
  private final Integer startSeconds;
  private final Integer endSeconds;
  private final String description;
  private final SeverityThreshold severity;

  /**
   * Captures the community warning form before use-case validation.
   *
   * @param mediaId selected movie identity
   * @param authorId identity of the submitting account
   * @param categoryName selected trigger category name
   * @param startSeconds entered start time, or null if omitted
   * @param endSeconds entered end time, or null if omitted
   * @param description entered account of the triggering content
   * @param severity selected severity threshold
   */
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
