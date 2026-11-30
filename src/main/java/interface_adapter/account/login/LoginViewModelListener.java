package interface_adapter.account.login;

/** Observer notified when login display state changes. */
public interface LoginViewModelListener {

  /** The login state was updated. */
  void stateChanged();
}
