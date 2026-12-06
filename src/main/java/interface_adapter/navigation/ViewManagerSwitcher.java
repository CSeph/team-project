package interface_adapter.navigation;

import interface_adapter.ViewManagerModel;

/**
 * Adapts presenter navigation requests to active-view updates and shared view-manager
 * notifications.
 */
public class ViewManagerSwitcher implements ViewSwitcher {

  private final ViewManagerModel viewManagerModel;

  /**
   * Connects the navigation adapter to the view-manager model supplied by application composition.
   *
   * @param viewManagerModel model whose observers display the selected view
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
