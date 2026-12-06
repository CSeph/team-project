package interface_adapter.timeline;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.warning.ConsolidatedTriggerWarning;
import java.util.List;
import java.util.Set;

/**
 * Immutable snapshot of consolidated timeline display and filter state.
 */
public class TimelineState {
  private String mediaId = "";
  private List<ConsolidatedTriggerWarning> warnings = List.of();
  private Set<TriggerCategory> activeCategories = Set.of();
  private int totalWarningCount;
  private int totalWarningTypeCount;
  private SeverityThreshold minSeverity;
  private boolean loading;
  private String errorMessage;

  /**
   * Creates an empty default timeline state.
   */
  public TimelineState() {}

  /**
   * Returns the currently loaded media identifier.
   *
   * @return media ID
   */
  public String getMediaId() {
    return mediaId;
  }

  /**
   * Updates the media identifier stored in state.
   *
   * @param mediaId media ID
   */
  public void setMediaId(String mediaId) {
    this.mediaId = mediaId == null ? "" : mediaId;
  }

  /**
   * Returns the filtered consolidated warnings for display.
   *
   * @return consolidated warning list
   */
  public List<ConsolidatedTriggerWarning> getWarnings() {
    return warnings;
  }

  /**
   * Replaces the displayed consolidated warnings.
   *
   * @param warnings consolidated warning list
   */
  public void setWarnings(List<ConsolidatedTriggerWarning> warnings) {
    this.warnings = warnings == null ? List.of() : List.copyOf(warnings);
  }

  /** Returns the number of consolidated warnings before category and severity filters. */
  public int getTotalWarningCount() {
    return totalWarningCount;
  }

  /** Stores the number of consolidated warnings before category and severity filters. */
  public void setTotalWarningCount(int totalWarningCount) {
    this.totalWarningCount = Math.max(0, totalWarningCount);
  }

  /** Returns the number of warning types represented before filters. */
  public int getTotalWarningTypeCount() {
    return totalWarningTypeCount;
  }

  /** Stores the number of warning types represented before filters. */
  public void setTotalWarningTypeCount(int totalWarningTypeCount) {
    this.totalWarningTypeCount = Math.max(0, totalWarningTypeCount);
  }

  /**
   * Returns the categories passed to the most recent timeline request.
   *
   * @return active category filters
   */
  public Set<TriggerCategory> getActiveCategories() {
    return activeCategories;
  }

  /**
   * Replaces the active category filter set.
   *
   * @param activeCategories selected category filters
   */
  public void setActiveCategories(Set<TriggerCategory> activeCategories) {
    this.activeCategories = activeCategories == null ? Set.of() : Set.copyOf(activeCategories);
  }

  /**
   * Returns the minimum severity threshold filter, or {@code null} when unfiltered.
   *
   * @return minimum severity threshold, or {@code null}
   */
  public SeverityThreshold getMinSeverity() {
    return minSeverity;
  }

  /**
   * Updates the minimum severity threshold filter.
   *
   * @param minSeverity minimum severity threshold, or {@code null}
   */
  public void setMinSeverity(SeverityThreshold minSeverity) {
    this.minSeverity = minSeverity;
  }

  /**
   * Indicates whether a timeline request is in progress.
   *
   * @return {@code true} while loading
   */
  public boolean isLoading() {
    return loading;
  }

  /**
   * Updates the loading flag.
   *
   * @param loading {@code true} while loading
   */
  public void setLoading(boolean loading) {
    this.loading = loading;
  }

  /**
   * Returns the current error message, or {@code null} when healthy.
   *
   * @return error message, or {@code null}
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Updates the current error message.
   *
   * @param errorMessage error text, or {@code null}
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
