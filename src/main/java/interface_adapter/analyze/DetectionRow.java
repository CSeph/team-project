package interface_adapter.analyze;

/**
 * Carries one presenter-formatted detection row from the Analyze presenter to the results table.
 */
public final class DetectionRow {

  private final String start;
  private final String end;
  private final String category;
  private final String captionText;
  private final String matchedTerm;
  private final String confidence;
  private final String response;

  /**
   * Stores presenter-formatted detection values for the Analyze view to display as one table row.
   *
   * @param start formatted caption start time
   * @param end formatted caption end time
   * @param category trigger category display name
   * @param captionText caption text containing the detected term
   * @param matchedTerm term matched by the detector
   * @param confidence formatted confidence percentage
   * @param response display text for the account's selected warning response
   */
  public DetectionRow(
      String start,
      String end,
      String category,
      String captionText,
      String matchedTerm,
      String confidence,
      String response) {
    this.start = start;
    this.end = end;
    this.category = category;
    this.captionText = captionText;
    this.matchedTerm = matchedTerm;
    this.confidence = confidence;
    this.response = response;
  }

  public String getStart() {
    return start;
  }

  public String getEnd() {
    return end;
  }

  public String getCategory() {
    return category;
  }

  public String getCaptionText() {
    return captionText;
  }

  public String getMatchedTerm() {
    return matchedTerm;
  }

  public String getConfidence() {
    return confidence;
  }

  public String getResponse() {
    return response;
  }
}
