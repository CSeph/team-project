package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.warning.ConsolidatedTriggerWarning;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import interface_adapter.timeline.WarningDetailsController;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * Swing panel displaying the consolidated trigger warning timeline and filter controls for a
 * selected media item (UC 7).
 */
public final class TriggerTimelinePanel extends JPanel {
  private static final int GAP = 12;

  private final TimelineViewModel viewModel;
  private final TimelineController timelineController;
  private WarningDetailsController warningDetailsController;
  private WarningDetailsViewModel warningDetailsViewModel;
  private final JLabel statusLabel = new JLabel(" ");
  private final JPanel categoryFilters = new JPanel(new FlowLayout(FlowLayout.LEADING));
  private final JComboBox<String> severityFilter =
      new JComboBox<>(new String[] {"Any severity", "Low", "Medium", "High"});
  private final Set<TriggerCategory> knownCategories = new LinkedHashSet<>();
  private final DefaultListModel<ConsolidatedTriggerWarning> warningRows =
      new DefaultListModel<>();
  private final JList<ConsolidatedTriggerWarning> warningList = new JList<>(warningRows);
  private String knownMediaId = "";

  /**
   * Builds the consolidated timeline panel observing {@link TimelineViewModel}.
   *
   * @param viewModel observable timeline state
   * @param timelineController controller handling timeline load and filter requests
   */
  public TriggerTimelinePanel(
      TimelineViewModel viewModel, TimelineController timelineController) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.timelineController =
        Objects.requireNonNull(timelineController, "timelineController must not be null");
    setName("triggerTimelinePanel");
    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    final JPanel filters = new JPanel(new BorderLayout(GAP, 0));
    filters.add(categoryFilters, BorderLayout.CENTER);
    final JPanel filterActions = new JPanel(new FlowLayout(FlowLayout.TRAILING));
    filterActions.add(new JLabel("Minimum severity:"));
    filterActions.add(severityFilter);
    final JButton applyFilters = new JButton("Apply filters");
    applyFilters.addActionListener(event -> applySelectedFilters());
    filterActions.add(applyFilters);
    final JButton clearFilters = new JButton("Clear filters");
    clearFilters.addActionListener(event -> clearFilters());
    filterActions.add(clearFilters);
    filters.add(filterActions, BorderLayout.EAST);
    add(filters, BorderLayout.NORTH);
    warningList.setName("triggerTimelineWarnings");
    warningList.setCellRenderer(new WarningCellRenderer());
    warningList.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent event) {
            if (event.getClickCount() == 2 && warningDetailsController != null) {
              final ConsolidatedTriggerWarning warning = warningList.getSelectedValue();
              if (warning != null) {
                openDetails(warning.getId());
              }
            }
          }
        });
    add(new JScrollPane(warningList), BorderLayout.CENTER);
    add(statusLabel, BorderLayout.SOUTH);
    this.viewModel.addListener(this::refresh);
    refresh();
  }

  /**
   * Connects the details controller used when a user selects a consolidated warning row.
   *
   * @param warningDetailsController controller for UC 8 details view
   */
  public void setWarningDetailsController(WarningDetailsController warningDetailsController) {
    this.warningDetailsController = warningDetailsController;
  }

  /** Connects UC 8 details state so a selected row opens its expanded report dialog. */
  public void setWarningDetailsController(
      WarningDetailsController controller, WarningDetailsViewModel detailsViewModel) {
    warningDetailsController = Objects.requireNonNull(controller);
    warningDetailsViewModel = Objects.requireNonNull(detailsViewModel);
  }

  private void openDetails(String warningId) {
    final WarningDetailsController controller = warningDetailsController;
    final WarningDetailsViewModel detailsViewModel = warningDetailsViewModel;
    if (detailsViewModel == null) {
      controller.openDetails(warningId);
      return;
    }
    final Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
    ForkJoinPool.commonPool()
        .execute(
            () -> {
              controller.openDetails(warningId);
              javax.swing.SwingUtilities.invokeLater(
                  () -> {
                    final WarningDetailsDialog dialog =
                        new WarningDetailsDialog(owner, detailsViewModel);
                    dialog.pack();
                    dialog.setLocationRelativeTo(owner);
                    dialog.setVisible(true);
                  });
            });
  }

  /**
   * Loads the consolidated timeline for the specified media item and user session.
   *
   * @param mediaId target media identifier
   * @param username current logged-in username, or {@code null}
   */
  public void showTimeline(String mediaId, String username) {
    timelineController.loadTimeline(mediaId, username);
  }

  /**
   * Forwards user filter changes to {@link TimelineController}.
   *
   * @param categories selected categories (empty for all)
   * @param minSeverity minimum severity threshold, or {@code null} for any
   */
  public void applyFilter(Set<TriggerCategory> categories, SeverityThreshold minSeverity) {
    final TimelineState state = viewModel.getState();
    timelineController.applyFilter(state.getMediaId(), categories, minSeverity);
  }

  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final TimelineState state = viewModel.getState();
    if (state.isLoading()) {
      statusLabel.setText("Loading consolidated timeline...");
    } else if (state.getErrorMessage() != null) {
      statusLabel.setText(state.getErrorMessage());
    } else {
      final List<ConsolidatedTriggerWarning> warnings = state.getWarnings();
      statusLabel.setText(
          warnings.isEmpty()
              ? "No trigger warnings are currently available."
              : warnings.size() + " consolidated trigger warnings.");
    }
    warningRows.clear();
    for (ConsolidatedTriggerWarning warning : state.getWarnings()) {
      warningRows.addElement(warning);
    }
    severityFilter.setSelectedItem(
        state.getMinSeverity() == null
            ? "Any severity"
            : titleCase(state.getMinSeverity().name()));
    if (!knownMediaId.equals(state.getMediaId())) {
      knownMediaId = state.getMediaId();
      knownCategories.clear();
    }
    for (ConsolidatedTriggerWarning warning : state.getWarnings()) {
      knownCategories.add(warning.getCategory());
    }
    rebuildCategoryFilters(state.getActiveCategories());
  }

  private void rebuildCategoryFilters(Set<TriggerCategory> activeCategories) {
    categoryFilters.removeAll();
    for (TriggerCategory category : knownCategories) {
      final JCheckBox checkbox = new JCheckBox(category.getDisplayName());
      checkbox.setSelected(activeCategories.isEmpty() || activeCategories.contains(category));
      checkbox.putClientProperty("triggerCategory", category);
      categoryFilters.add(checkbox);
    }
    categoryFilters.revalidate();
    categoryFilters.repaint();
  }

  private void applySelectedFilters() {
    final Set<TriggerCategory> selectedCategories = new LinkedHashSet<>();
    for (java.awt.Component component : categoryFilters.getComponents()) {
      if (component instanceof JCheckBox) {
        final JCheckBox checkbox = (JCheckBox) component;
        if (checkbox.isSelected()) {
          selectedCategories.add((TriggerCategory) checkbox.getClientProperty("triggerCategory"));
        }
      }
    }
    final String selectedSeverity = (String) severityFilter.getSelectedItem();
    final SeverityThreshold minSeverity =
        selectedSeverity == null || "Any severity".equals(selectedSeverity)
            ? null
            : SeverityThreshold.valueOf(selectedSeverity.toUpperCase());
    applyFilter(selectedCategories, minSeverity);
  }

  private void clearFilters() {
    for (java.awt.Component component : categoryFilters.getComponents()) {
      if (component instanceof JCheckBox) {
        ((JCheckBox) component).setSelected(true);
      }
    }
    severityFilter.setSelectedItem("Any severity");
    applyFilter(Set.of(), null);
  }

  private static String titleCase(String value) {
    return value.substring(0, 1) + value.substring(1).toLowerCase();
  }

  private static final class WarningCellRenderer extends DefaultListCellRenderer {
    @Override
    public java.awt.Component getListCellRendererComponent(
        JList<?> list, Object value, int index, boolean selected, boolean focused) {
      final JLabel label =
          (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
      if (value instanceof ConsolidatedTriggerWarning) {
        final ConsolidatedTriggerWarning warning = (ConsolidatedTriggerWarning) value;
        label.setText(
            warning.getCategory().getDisplayName()
                + " | "
                + warning.getLocation().formatLocation()
                + " | "
                + titleCase(warning.getSeverity().name())
                + " | "
                + warning.getConfidenceScore()
                + "% confidence | "
                + warning.getDescription());
      }
      return label;
    }
  }
}
