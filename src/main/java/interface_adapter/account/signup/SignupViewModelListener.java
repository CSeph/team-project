package interface_adapter.account.signup;

/** Observer notified when signup display state changes. */
public interface SignupViewModelListener {

  /** The signup state was updated. */
  void stateChanged();
}
