package interface_adapter.account.signup;

import java.util.ArrayList;
import java.util.List;

/** The ViewModel for the Signup View. */
public class SignupViewModel {
  public static final String TITLE_LABEL = "Create an Account";
  public static final String USERNAME_LABEL = "Choose username";
  public static final String PASSWORD_LABEL = "Choose password";
  public static final String REPEAT_PASSWORD_LABEL = "Enter password again";

  public static final String SIGNUP_BUTTON_LABEL = "Sign up";
  public static final String TO_LOGIN_BUTTON_LABEL = "Sign In";

  private final List<SignupViewModelListener> listeners = new ArrayList<>();

  public static final String VIEW_NAME = "sign up";

  private SignupState state = new SignupState();

  // Getter
  public SignupState getState() {
    return this.state;
  }

  // Setter
  /**
   * Replaces presenter-supplied signup state and notifies the registered registration-view
   * observers.
   *
   * @param state new signup presentation values supplied by the presenter
   */
  public void setState(SignupState state) {
    this.state = state;
    notifyStateChanged();
  }

  /**
   * Registers an observer that refreshes the signup view from presenter-supplied state.
   *
   * @param listener observer of signup presentation changes
   */
  public void addListener(SignupViewModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies registered signup observers after the presenter updates the view state. */
  public void notifyStateChanged() {
    for (SignupViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }

  private boolean resetRequested = false;

  /** Marks the signup form for reset after registration and notifies its view observers. */
  public void requestReset() {
    resetRequested = true;
    notifyStateChanged();
  }

  public boolean isResetRequested() {
    return resetRequested;
  }

  /** Clears the reset request after the signup view has acknowledged and reset its input fields. */
  public void clearResetRequest() {
    resetRequested = false;
  }
}
