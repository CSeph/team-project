package interface_adapter.account.settings;

import java.util.ArrayList;
import java.util.List;

/** The ViewModel for the EditTriggerProfile View. */
public class EditTriggerProfileViewModel {
  public static final String VIEW_NAME = "edit trigger profile";

  private final List<EditTriggerProfileViewModelListener> listeners = new ArrayList<>();

  private EditTriggerProfileState state = new EditTriggerProfileState();

  // Getter
  public EditTriggerProfileState getState() {
    return state;
  }

  // Setter
  public void setState(EditTriggerProfileState state) {
    this.state = state;
  }

  /**
   * Registers an observer that refreshes the account-settings view from presenter-supplied state.
   *
   * @param listener observer of account-settings presentation changes
   */
  public void addListener(EditTriggerProfileViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered account-settings observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (EditTriggerProfileViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
