package interface_adapter.account.signup;

import java.util.ArrayList;
import java.util.List;

/**
 * The ViewModel for the Signup View.
 */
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
    public void setState(SignupState state) {
        this.state = state;
        notifyStateChanged();
    }

    public void addListener(SignupViewModelListener listener) {
        listeners.add(listener);
    }

    public void notifyStateChanged() {
        for (SignupViewModelListener listener : listeners) {
            listener.stateChanged();
        }
    }

    private boolean resetRequested = false;

    public void requestReset() {
        resetRequested = true;
        notifyStateChanged();
    }

    public boolean isResetRequested() {
        return resetRequested;
    }

    public void clearResetRequest() {
        resetRequested = false;
    }
}