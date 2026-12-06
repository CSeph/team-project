package interface_adapter.account.login;

/** Receives login-state notifications so the sign-in view can refresh its fields and errors. */
public interface LoginViewModelListener {
  /** The login state was updated. */
  void stateChanged();
}
