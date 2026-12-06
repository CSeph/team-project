package interface_adapter.account.logged_in;

/** Receives signed-in account and password-result notifications from the account view model. */
public interface LoggedInViewModelListener {
  /** The logged-in state was updated. */
  void stateChanged();

  /** A password change attempt occurred. */
  void passwordChanged();
}
