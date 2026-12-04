package use_case.analyze;

import entity.TriggerCategory;
import entity.WarningResponse;

import java.util.List;
import java.util.Map;

public interface SelectedTriggersDataAccessInterface {

    List<TriggerCategory> getSelectedTriggers();

    default Map<TriggerCategory, WarningResponse> getWarningResponses() {
        return Map.of();
    }
}