package interface_adapter.account.login;

import java.util.ArrayList;
import java.util.List;

/** The View Model for the Login View. */
public class LoginViewModel {

  private final List<LoginViewModelListener> listeners = new ArrayList<>();

  public static final String VIEW_NAME = "log in";

  private LoginState state = new LoginState();

  public LoginState getState() {
    return this.state;
  }

  public void setState(LoginState state) {
    this.state = state;
  }

  /**
   * Registers an observer of subsequent state changes.
   *
   * @param listener observer to register
   */
  public void addListener(LoginViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies observers that display state may have changed. */
  public void notifyStateChanged() {
    for (LoginViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
