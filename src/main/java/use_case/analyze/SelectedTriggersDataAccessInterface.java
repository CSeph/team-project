package use_case.analyze;

import entity.TriggerCategory;

import java.util.List;

public interface SelectedTriggersDataAccessInterface {

    List<TriggerCategory> getSelectedTriggers();
}