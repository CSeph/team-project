package use_case.analyze;

import entity.TriggerCategory;
import entity.WarningResponse;
import java.util.List;
import java.util.Map;

/** Read port for the signed-in account's selected triggers and warning responses. */
public interface SelectedTriggersDataAccessInterface {

  /**
   * Loads the active account's trigger-category selection for analysis.
   *
   * @return selected categories, or an empty list when no selection is stored
   */
  List<TriggerCategory> getSelectedTriggers();

  /**
   * Loads the available response settings accompanying the selected trigger categories.
   *
   * @return category responses, or an empty map when the implementation has none
   */
  default Map<TriggerCategory, WarningResponse> getWarningResponses() {
    return Map.of();
  }
}
