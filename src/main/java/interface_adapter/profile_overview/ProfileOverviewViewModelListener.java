package interface_adapter.profile_overview;

/**
 * Receives profile-state notifications so a registered profile view can refresh its displayed
 * account.
 */
public interface ProfileOverviewViewModelListener {

  /** Requests a profile-view refresh after the presenter changes the overview state. */
  void stateChanged();
}
