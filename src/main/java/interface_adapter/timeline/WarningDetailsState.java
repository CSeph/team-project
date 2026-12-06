package interface_adapter.timeline;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import java.util.List;

/**
 * Presentation state snapshot for UC 8 (View Consolidated Trigger Warning Details).
 */
public class WarningDetailsState {
  private ConsolidatedTriggerWarning warning;
  private List<TriggerWarningEntry> contributingEntries = List.of();
  private String errorMessage;
  private boolean loading;

  /**
   * Creates an empty warning details state.
   */
  public WarningDetailsState() {}

  /**
   * Returns the selected consolidated warning, or {@code null} when none is loaded.
   *
   * @return selected consolidated warning, or {@code null}
   */
  public ConsolidatedTriggerWarning getWarning() {
    return warning;
  }

  /**
   * Updates the selected consolidated warning.
   *
   * @param warning consolidated warning, or {@code null}
   */
  public void setWarning(ConsolidatedTriggerWarning warning) {
    this.warning = warning;
  }

  /**
   * Returns the contributing raw entries shown inside the expanded view.
   *
   * @return immutable list of contributing entries
   */
  public List<TriggerWarningEntry> getContributingEntries() {
    return contributingEntries;
  }

  /**
   * Replaces the list of contributing raw entries.
   *
   * @param contributingEntries raw entries that formed the consolidated warning
   */
  public void setContributingEntries(List<TriggerWarningEntry> contributingEntries) {
    this.contributingEntries =
        contributingEntries == null ? List.of() : List.copyOf(contributingEntries);
  }

  /**
   * Returns the latest error message, or {@code null} when healthy.
   *
   * @return error message, or {@code null}
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Updates the latest error message.
   *
   * @param errorMessage error message, or {@code null}
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }

  public boolean isLoading() {
    return loading;
  }

  public void setLoading(boolean loading) {
    this.loading = loading;
  }
}
