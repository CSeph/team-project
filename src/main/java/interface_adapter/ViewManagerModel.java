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
   * Registers a composition-supplied observer that updates navigation when the active view changes.
   *
   * @param listener observer of the active view name
   */
  public void addListener(ViewManagerModelListener listener) {
    listeners.add(listener);
  }

  /**
   * Notifies registered observers after a presenter or navigation adapter changes the active view.
   */
  public void notifyViewChanged() {
    for (ViewManagerModelListener listener : listeners) {
      listener.viewChanged();
    }
  }
}
