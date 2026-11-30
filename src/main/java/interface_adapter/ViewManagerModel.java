package interface_adapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Model for the View Manager. Its state is the name of the View which is currently active. An
 * initial state of "" is used.
 */
public class ViewManagerModel {

  private final List<ViewManagerModelListener> listeners = new ArrayList<>();

  private String currentViewName = "";

  public String getCurrentViewName() {
    return this.currentViewName;
  }

  public void setState(String currentViewName) {
    this.currentViewName = currentViewName;
  }

  /**
   * Registers an observer of subsequent state changes.
   *
   * @param listener observer to register
   */
  public void addListener(ViewManagerModelListener listener) {
    listeners.add(listener);
  }

  /** Notifies observers that the active view may have changed. */
  public void notifyViewChanged() {
    for (ViewManagerModelListener listener : listeners) {
      listener.viewChanged();
    }
  }
}
