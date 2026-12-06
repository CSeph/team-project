package interface_adapter.account.logged_in;

import java.util.ArrayList;
import java.util.List;

/** The View Model for the Logged In View. */
public class LoggedInViewModel {
  private final List<LoggedInViewModelListener> listeners = new ArrayList<>();

  public static final String VIEW_NAME = "logged in";

  private LoggedInState state = new LoggedInState();

  // Getter
  public LoggedInState getState() {
    return this.state;
  }

  // Setter
  public void setState(LoggedInState state) {
    this.state = state;
  }

  /**
   * Registers an observer that refreshes the signed-in account view from presenter-supplied state.
   *
   * @param listener observer of signed-in account presentation changes
   */
  public void addListener(LoggedInViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered signed-in account observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (LoggedInViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }

  /**
   * Notifies account-view observers after the password-change presenter updates its result state.
   */
  public void notifyPasswordChangeUpdate() {
    for (LoggedInViewModelListener listener : listeners) {
      listener.passwordChanged();
    }
  }
}
