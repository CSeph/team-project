package interface_adapter.account.settings;

import java.util.ArrayList;
import java.util.List;

public class EditTriggerProfileViewModel {
    public static final String VIEW_NAME = "edit trigger profile";
    private final List<EditTriggerProfileViewModelListener> listeners = new ArrayList<>();
    private EditTriggerProfileState state = new EditTriggerProfileState();

    public EditTriggerProfileState getState() {
        return state;
    }

    public void setState(EditTriggerProfileState state) {
        this.state = state;
    }

    public void addListener(EditTriggerProfileViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (EditTriggerProfileViewModelListener listener : listeners) {
            listener.stateChanged();
        }
    }
}