package interface_adapter.profile_overview;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds presenter-supplied profile state and notifies observers that refresh the profile overview.
 */
public class ProfileOverviewViewModel {

  public static final String VIEW_NAME = "profile overview";

  private final List<ProfileOverviewViewModelListener> listeners = new ArrayList<>();
  private ProfileOverviewState state = new ProfileOverviewState();

  public ProfileOverviewState getState() {
    return state;
  }

  public void setState(ProfileOverviewState state) {
    this.state = state;
  }

  /**
   * Registers an observer that refreshes the profile-overview view from presenter-supplied state.
   *
   * @param listener observer of profile-overview presentation changes
   */
  public void addListener(ProfileOverviewViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered profile-overview observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (ProfileOverviewViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
