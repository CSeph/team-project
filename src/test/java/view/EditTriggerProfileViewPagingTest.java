package view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerPreference;
import entity.TriggerProfile;
import entity.WarningResponse;
import interface_adapter.account.settings.EditTriggerProfileState;
import interface_adapter.account.settings.EditTriggerProfileViewModel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import org.junit.jupiter.api.Test;

class EditTriggerProfileViewPagingTest {

  @Test
  void showsSixCategoriesPerPageAndNextMovesOn() {
    final EditTriggerProfileView view = viewWith(13);

    assertEquals(
        List.of(
            "Category 01",
            "Category 02",
            "Category 03",
            "Category 04",
            "Category 05",
            "Category 06"),
        shownCategories(view));

    button(view, "Next").doClick();
    assertEquals("Category 07", shownCategories(view).get(0));
    assertEquals(6, shownCategories(view).size());

    button(view, "3").doClick();
    assertEquals(List.of("Category 13"), shownCategories(view));
  }

  @Test
  void pageNumbersKeepTheEndsAndTheCurrentNeighbours() {
    assertEquals(List.of(0, 1, 2, 3), EditTriggerProfileView.visiblePages(0, 4));
    assertEquals(List.of(0, -1, 9, 10, 11, -1, 21), EditTriggerProfileView.visiblePages(10, 22));
    assertEquals(List.of(0), EditTriggerProfileView.visiblePages(0, 1));
  }

  private static EditTriggerProfileView viewWith(int categoryCount) {
    final EditTriggerProfileViewModel viewModel = new EditTriggerProfileViewModel();
    final EditTriggerProfileView view = new EditTriggerProfileView(viewModel);
    final List<TriggerCategory> categories = new ArrayList<>();
    final TriggerProfile profile = new TriggerProfile();
    for (int i = 1; i <= categoryCount; i++) {
      final String number = String.format("%02d", i);
      final TriggerCategory category = new TriggerCategory("c" + number, "Category " + number);
      categories.add(category);
      profile.addPreference(
          category,
          new TriggerPreference(category, SeverityThreshold.LOW, WarningResponse.SHOW_WARNING));
    }
    final EditTriggerProfileState state = viewModel.getState();
    state.setAvailableCategories(categories);
    state.setTriggerProfile(profile);
    state.setUsername("seph");
    viewModel.setState(state);
    viewModel.notifyStateChanged();
    return view;
  }

  private static List<String> shownCategories(Container root) {
    final List<String> names = new ArrayList<>();
    for (Component child : root.getComponents()) {
      if (child instanceof JCheckBox && ((JCheckBox) child).getText().startsWith("Category ")) {
        names.add(((JCheckBox) child).getText());
      }
      if (child instanceof Container) {
        names.addAll(shownCategories((Container) child));
      }
    }
    return names;
  }

  private static JButton button(Container root, String text) {
    for (Component child : root.getComponents()) {
      if (child instanceof JButton && text.equals(((JButton) child).getText())) {
        return (JButton) child;
      }
      if (child instanceof Container) {
        final JButton found = button((Container) child, text);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
