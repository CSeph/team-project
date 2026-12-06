package interface_adapter.navigation;

/**
 * Accepts presenter navigation requests without exposing the outer view manager or Swing layout.
 */
public interface ViewSwitcher {

  /**
   * Requests that the navigation implementation display the view named by the calling presenter.
   *
   * @param viewName registered view name supplied by a presenter or controller
   */
  void switchTo(String viewName);
}
