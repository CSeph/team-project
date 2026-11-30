package interface_adapter;

/** Observer notified when the selected application view changes. */
public interface ViewManagerModelListener {

  /** Update which view is currently being displayed. */
  void viewChanged();
}
