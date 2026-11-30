package interface_adapter.profile_overview;

import java.util.ArrayList;
import java.util.List;

/** Stores profile display state and notifies interested views. */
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
   * Registers an observer of subsequent state changes.
   *
   * @param listener observer to register
   */
  public void addListener(ProfileOverviewViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies observers that display state may have changed. */
  public void notifyStateChanged() {
    for (ProfileOverviewViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
