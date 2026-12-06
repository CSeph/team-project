package interface_adapter;

/** Receives navigation notifications from the shared view-manager model. */
public interface ViewManagerModelListener {

  /** Update which view is currently being displayed. */
  void viewChanged();
}
