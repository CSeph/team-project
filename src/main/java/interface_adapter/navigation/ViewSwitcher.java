package interface_adapter.navigation;

/** Navigation port for selecting a view without depending on Swing. */
public interface ViewSwitcher {

  /**
   * Requests navigation to the identified view.
   *
   * @param viewName identifier of the view to display
   */
  void switchTo(String viewName);
}
