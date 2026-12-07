package interface_adapter.account.login;

import java.util.ArrayList;
import java.util.List;

/** The View Model for the Login View. */
public class LoginViewModel {

  private final List<LoginViewModelListener> listeners = new ArrayList<>();

  public static final String VIEW_NAME = "log in";

  private LoginState state = new LoginState();

  private boolean resetRequested = false;

  // Getter

  public LoginState getState() {
    return this.state;
  }

  // Setter
  /**
   * Replaces presenter-supplied login state and notifies the registered sign-in-view observers.
   *
   * @param state new login presentation values supplied by the presenter
   */
  public void setState(LoginState state) {
    this.state = state;
    notifyStateChanged();
  }

  /**
   * Registers an observer that refreshes the login view from presenter-supplied state.
   *
   * @param listener observer of login presentation changes
   */
  public void addListener(LoginViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered login observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (LoginViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }

  /** Requests that the view reset its fields. */
  public void requestReset() {
    resetRequested = true;
    notifyStateChanged();
  }

  public boolean isResetRequested() {
    return resetRequested;
  }

  /** Clears the pending reset request. */
  public void clearResetRequest() {
    resetRequested = false;
  }
}
