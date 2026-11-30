package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewManagerModelListener;
import java.awt.CardLayout;
import javax.swing.JPanel;

/**
 * The View Manager for the program. It listens for property change events in the ViewManagerModel
 * and updates which View should be visible.
 */
public class ViewManager implements ViewManagerModelListener {
  private final CardLayout cardLayout;
  private final JPanel views;
  private final ViewManagerModel viewManagerModel;

  /**
   * Connects the navigation model to the application's existing card layout.
   *
   * @param views container holding the registered views
   * @param cardLayout layout used to select the visible view
   * @param viewManagerModel model identifying the requested view
   */
  public ViewManager(JPanel views, CardLayout cardLayout, ViewManagerModel viewManagerModel) {
    this.views = views;
    this.cardLayout = cardLayout;
    this.viewManagerModel = viewManagerModel;
    this.viewManagerModel.addListener(this);
  }

  @Override
  public void viewChanged() {
    cardLayout.show(views, viewManagerModel.getCurrentViewName());
  }
}
