package interface_adapter.navigation;

import interface_adapter.ViewManagerModel;

/** Adapts navigation requests to the existing view-manager model. */
public class ViewManagerSwitcher implements ViewSwitcher {

  private final ViewManagerModel viewManagerModel;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param viewManagerModel model that stores the active view name
   */
  public ViewManagerSwitcher(ViewManagerModel viewManagerModel) {
    this.viewManagerModel = viewManagerModel;
  }

  @Override
  public void switchTo(String viewName) {
    viewManagerModel.setState(viewName);
    viewManagerModel.notifyViewChanged();
  }
}
