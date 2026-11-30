package entity;

/** A category-specific sensitivity, warning response, and selection state. */
public final class TriggerPreference {

  private final TriggerCategory category;
  private final SeverityThreshold severityThreshold;
  private final WarningResponse warningResponse;
  private boolean isSelected;

  /**
   * Creates an initially unselected preference with the supplied category settings.
   *
   * @param category trigger category associated with this preference
   * @param severityThreshold selected sensitivity threshold
   * @param warningResponse selected response when trigger content is detected
   */
  public TriggerPreference(
      TriggerCategory category,
      SeverityThreshold severityThreshold,
      WarningResponse warningResponse) {
    if (category == null) {
      throw new IllegalArgumentException("The trigger category cannot be null.");
    }
    if (warningResponse == null) {
      throw new IllegalArgumentException("The warning response to the trigger is invalid.");
    }
    if (severityThreshold == null) {
      throw new IllegalArgumentException("The severity threshold to the trigger is invalid.");
    }

    this.category = category;
    this.severityThreshold = severityThreshold;
    this.warningResponse = warningResponse;
    this.isSelected = false;
  }

  public TriggerCategory getCategory() {
    return category;
  }

  public SeverityThreshold getSeverityThreshold() {
    return severityThreshold;
  }

  public WarningResponse getWarningResponse() {
    return warningResponse;
  }

  /**
   * Returns whether the saved preference is selected.
   *
   * @return current selection state
   */
  public boolean isSelected() {
    return isSelected;
  }

  /** Marks this category preference as unselected. */
  public void deselect() {
    isSelected = false;
  }

  /** Marks this category preference as selected. */
  public void selected() {
    isSelected = true;
  }
}
