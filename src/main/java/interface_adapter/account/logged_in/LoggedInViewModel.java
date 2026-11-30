package interface_adapter.account.logged_in;

import java.util.ArrayList;
import java.util.List;

/** The View Model for the Logged In View. */
public class LoggedInViewModel {

  private final List<LoggedInViewModelListener> listeners = new ArrayList<>();

  public static final String VIEW_NAME = "logged in";

  private LoggedInState state = new LoggedInState();

  public LoggedInState getState() {
    return this.state;
  }

  public void setState(LoggedInState state) {
    this.state = state;
  }

  /**
   * Registers an observer of subsequent state changes.
   *
   * @param listener observer to register
   */
  public void addListener(LoggedInViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies observers that display state may have changed. */
  public void notifyStateChanged() {
    for (LoggedInViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }

  /** Notifies observers that the password-change result is available. */
  public void notifyPasswordChangeUpdate() {
    for (LoggedInViewModelListener listener : listeners) {
      listener.passwordChanged();
    }
  }
}
