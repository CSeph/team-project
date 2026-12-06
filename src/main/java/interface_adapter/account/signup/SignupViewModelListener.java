package interface_adapter.account.signup;

/**
 * Receives signup state notifications so the registration view can refresh its fields and errors.
 */
public interface SignupViewModelListener {
  /** The signup state was updated. */
  void stateChanged();
}
