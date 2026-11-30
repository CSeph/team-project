package interface_adapter.profile_overview;

/** Observer notified when profile display state changes. */
public interface ProfileOverviewViewModelListener {

  /** Handles a notification that display state may have changed. */
  void stateChanged();
}
