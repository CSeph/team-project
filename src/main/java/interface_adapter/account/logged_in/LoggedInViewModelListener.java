package interface_adapter.account.logged_in;

/** Observer notified when the logged-in display state changes. */
public interface LoggedInViewModelListener {

  /** The logged-in state was updated. */
  void stateChanged();

  /** A password change attempt occurred. */
  void passwordChanged();
}
