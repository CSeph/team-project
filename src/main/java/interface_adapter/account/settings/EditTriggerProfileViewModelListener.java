package interface_adapter.account.settings;

/** Receives account-settings state notifications from the observable edit-profile model. */
public interface EditTriggerProfileViewModelListener {
  /** The editing trigger profile state was updated. */
  void stateChanged();
}
