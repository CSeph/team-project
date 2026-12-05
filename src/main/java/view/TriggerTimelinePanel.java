package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.LocationBound;
import entity.warning.ConsolidatedTriggerWarning;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import interface_adapter.timeline.WarningDetailsController;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import view.CommunityWarningsView.AccuracyReviewAction;

/** Consolidated warnings for one movie, shown as timed events and a separate untimed list. */
public final class TriggerTimelinePanel extends JPanel {
  private static final int GAP = 12;
  private static final Color TIMELINE_COLOR = new Color(118, 129, 145);
  private static final Color CARD_COLOR = new Color(248, 249, 251);

  private final TimelineViewModel viewModel;
  private final TimelineController timelineController;
  private WarningDetailsController warningDetailsController;
  private WarningDetailsViewModel warningDetailsViewModel;
  private Supplier<Boolean> signedIn = () -> false;
  private AccuracyReviewAction submitIndividualReview;
  private final JLabel statusLabel = new JLabel(" ");
  private final JPanel categoryFilters = new JPanel(new FlowLayout(FlowLayout.LEADING));
  private final JPanel filtersPanel = new JPanel(new BorderLayout(GAP, GAP));
  private final JComboBox<String> severityFilter =
      new JComboBox<>(new String[] {"Any severity", "Low", "Medium", "High"});
  private final JComboBox<String> timeBoundFilter =
      new JComboBox<>(new String[] {"My profile", "Tightest", "Average", "Widest"});
  private final Set<TriggerCategory> knownCategories = new LinkedHashSet<>();
  private final IdentityHashMap<ConsolidatedTriggerWarning, TriggerLocation> profileLocations =
      new IdentityHashMap<>();
  private final JPanel warningSections = new JPanel();
  private String knownMediaId = "";
  private String selectedTimeBound = "My profile";

  /** Builds the consolidated timeline and its collapsed filter controls. */
  public TriggerTimelinePanel(
      TimelineViewModel viewModel, TimelineController timelineController) {
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.timelineController =
        Objects.requireNonNull(timelineController, "timelineController must not be null");
    setName("triggerTimelinePanel");
    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));

    final JButton toggleFilters = new JButton("Filter warnings");
    toggleFilters.setName("toggleTimelineFilters");
    filtersPanel.setName("timelineFilters");
    filtersPanel.setVisible(false);
    final JPanel filterControls = new JPanel(new BorderLayout(GAP, 0));
    filterControls.add(categoryFilters, BorderLayout.CENTER);
    final JPanel filterActions = new JPanel(new FlowLayout(FlowLayout.TRAILING));
    filterActions.add(new JLabel("Minimum severity:"));
    filterActions.add(severityFilter);
    filterActions.add(new JLabel("Time bounds:"));
    timeBoundFilter.setName("timelineTimeBoundFilter");
    filterActions.add(timeBoundFilter);
    final JButton applyFilters = new JButton("Apply filters");
    applyFilters.addActionListener(event -> applySelectedFilters());
    filterActions.add(applyFilters);
    final JButton clearFilters = new JButton("Clear filters");
    clearFilters.addActionListener(event -> clearFilters());
    filterActions.add(clearFilters);
    timeBoundFilter.addActionListener(
        event -> {
          selectedTimeBound = (String) timeBoundFilter.getSelectedItem();
          refresh();
        });
    filterControls.add(filterActions, BorderLayout.EAST);
    filtersPanel.add(filterControls, BorderLayout.CENTER);
    toggleFilters.addActionListener(
        event -> {
          final boolean showing = !filtersPanel.isVisible();
          filtersPanel.setVisible(showing);
          toggleFilters.setText(showing ? "Hide filters" : "Filter warnings");
          revalidate();
        });

    final JPanel header = new JPanel(new BorderLayout());
    header.add(new JLabel("Trigger warning timeline"), BorderLayout.WEST);
    header.add(toggleFilters, BorderLayout.EAST);
    final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
    top.add(header, BorderLayout.NORTH);
    top.add(filtersPanel, BorderLayout.CENTER);
    add(top, BorderLayout.NORTH);

    warningSections.setLayout(new BoxLayout(warningSections, BoxLayout.Y_AXIS));
    add(new JScrollPane(warningSections), BorderLayout.CENTER);
    add(statusLabel, BorderLayout.SOUTH);
    this.viewModel.addListener(this::refresh);
    refresh();
  }

  /** Connects the details controller used when a consolidated warning is opened. */
  public void setWarningDetailsController(
      WarningDetailsController controller, WarningDetailsViewModel detailsViewModel) {
    warningDetailsController = Objects.requireNonNull(controller);
    warningDetailsViewModel = Objects.requireNonNull(detailsViewModel);
  }

  /** Connects review submission for individual community reports inside warning details. */
  public void setIndividualReportReview(
      Supplier<Boolean> signedIn, AccuracyReviewAction submitIndividualReview) {
    this.signedIn = Objects.requireNonNull(signedIn);
    this.submitIndividualReview = Objects.requireNonNull(submitIndividualReview);
  }

  private void openDetails(String warningId) {
    final WarningDetailsController controller = warningDetailsController;
    final WarningDetailsViewModel detailsViewModel = warningDetailsViewModel;
    if (controller == null || detailsViewModel == null) {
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
                        new WarningDetailsDialog(
                            owner,
                            detailsViewModel,
                            Boolean.TRUE.equals(signedIn.get()),
                            submitIndividualReview);
                    dialog.pack();
                    dialog.setLocationRelativeTo(owner);
                    dialog.setVisible(true);
                  });
            });
  }

  /** Loads the consolidated warnings for the selected movie. */
  public void showTimeline(String mediaId, String username) {
    timelineController.loadTimeline(mediaId, username);
  }

  /** Applies category and minimum-severity filters to the displayed movie. */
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
    warningSections.removeAll();
    if (state.isLoading()) {
      statusLabel.setText("Loading consolidated warnings...");
    } else if (state.getErrorMessage() != null) {
      statusLabel.setText(state.getErrorMessage());
    } else {
      statusLabel.setText(
          state.getWarnings().isEmpty()
              ? "No trigger warnings are currently available."
              : state.getWarnings().size() + " consolidated trigger warnings.");
    }

    if (!knownMediaId.equals(state.getMediaId())) {
      knownMediaId = state.getMediaId();
      knownCategories.clear();
      profileLocations.clear();
    }
    for (ConsolidatedTriggerWarning warning : state.getWarnings()) {
      knownCategories.add(warning.getCategory());
      profileLocations.putIfAbsent(warning, warning.getLocation());
      applyTimeBound(warning);
    }
    rebuildCategoryFilters(state.getActiveCategories());
    severityFilter.setSelectedItem(
        state.getMinSeverity() == null
            ? "Any severity"
            : titleCase(state.getMinSeverity().name()));

    final List<ConsolidatedTriggerWarning> timed = new ArrayList<>();
    final List<ConsolidatedTriggerWarning> untimed = new ArrayList<>();
    for (ConsolidatedTriggerWarning warning : state.getWarnings()) {
      if (warning.getLocation() instanceof TimeSpanLocation) {
        timed.add(warning);
      } else {
        untimed.add(warning);
      }
    }
    timed.sort(
        Comparator.comparingLong(
            warning -> ((TimeSpanLocation) warning.getLocation()).getStartMillis()));

    warningSections.add(sectionTitle("Timeline"));
    if (timed.isEmpty()) {
      warningSections.add(sectionMessage("There are no timed trigger warnings."));
    } else {
      for (int index = 0; index < timed.size(); index++) {
        warningSections.add(timedWarning(timed.get(index), index == timed.size() - 1));
        warningSections.add(Box.createVerticalStrut(6));
      }
    }

    warningSections.add(Box.createVerticalStrut(GAP));
    warningSections.add(sectionTitle("Untimed trigger warnings"));
    if (untimed.isEmpty()) {
      warningSections.add(sectionMessage("There are no untimed trigger warnings."));
    } else {
      for (ConsolidatedTriggerWarning warning : untimed) {
        warningSections.add(warningCard(warning));
        warningSections.add(Box.createVerticalStrut(6));
      }
    }
    warningSections.add(Box.createVerticalGlue());
    warningSections.revalidate();
    warningSections.repaint();
  }

  private void applyTimeBound(ConsolidatedTriggerWarning warning) {
    if ("Tightest".equals(selectedTimeBound)) {
      warning.setLocationBound(LocationBound.TIGHTEST);
    } else if ("Widest".equals(selectedTimeBound)) {
      warning.setLocationBound(LocationBound.WIDEST);
    } else if ("Average".equals(selectedTimeBound)) {
      warning.setLocationBound(LocationBound.AVERAGE);
    } else {
      warning.setLocation(profileLocations.get(warning));
    }
  }

  private JPanel timedWarning(ConsolidatedTriggerWarning warning, boolean last) {
    final JPanel row = new JPanel(new BorderLayout(8, 0));
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    final JPanel rail = new JPanel(new BorderLayout(4, 0));
    rail.setOpaque(false);
    final JLabel time = new JLabel(warning.getLocation().formatLocation());
    time.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
    rail.add(time, BorderLayout.WEST);
    rail.add(new TimelineMarker(last), BorderLayout.CENTER);
    row.add(rail, BorderLayout.WEST);
    row.add(warningCard(warning), BorderLayout.CENTER);
    return row;
  }

  private JPanel warningCard(ConsolidatedTriggerWarning warning) {
    final JPanel card = new JPanel(new BorderLayout(GAP, 4));
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    card.setBackground(CARD_COLOR);
    card.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(218, 222, 228)),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    final String heading =
        warning.getCategory().getDisplayName()
            + " · "
            + titleCase(warning.getSeverity().name())
            + " · "
            + warning.getConfidenceScore()
            + "% confidence";
    card.add(new JLabel(heading), BorderLayout.NORTH);
    final JTextArea description = new JTextArea(warning.getDescription(), 0, 36);
    description.setEditable(false);
    description.setFocusable(false);
    description.setLineWrap(true);
    description.setWrapStyleWord(true);
    description.setOpaque(false);
    card.add(description, BorderLayout.CENTER);
    final JButton details = new JButton("View consolidated warning and reports");
    details.addActionListener(event -> openDetails(warning.getId()));
    card.add(details, BorderLayout.SOUTH);
    return card;
  }

  private static JLabel sectionTitle(String title) {
    final JLabel label = new JLabel(title);
    label.setFont(label.getFont().deriveFont(java.awt.Font.BOLD, 16f));
    label.setBorder(BorderFactory.createEmptyBorder(2, 0, 8, 0));
    return label;
  }

  private static JLabel sectionMessage(String message) {
    final JLabel label = new JLabel(message);
    label.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
    return label;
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
    for (Component component : categoryFilters.getComponents()) {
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
    for (Component component : categoryFilters.getComponents()) {
      if (component instanceof JCheckBox) {
        ((JCheckBox) component).setSelected(true);
      }
    }
    severityFilter.setSelectedItem("Any severity");
    timeBoundFilter.setSelectedItem("My profile");
    applyFilter(Set.of(), null);
  }

  private static String titleCase(String value) {
    return value.substring(0, 1) + value.substring(1).toLowerCase();
  }

  private static final class TimelineMarker extends JPanel {
    private final boolean last;

    private TimelineMarker(boolean last) {
      this.last = last;
      setOpaque(false);
      setPreferredSize(new java.awt.Dimension(22, 86));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      final Graphics2D drawing = (Graphics2D) graphics.create();
      drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      final int x = getWidth() / 2;
      final int center = 13;
      drawing.setColor(TIMELINE_COLOR);
      if (!last) {
        drawing.drawLine(x, center + 5, x, getHeight());
      }
      drawing.fillOval(x - 5, center - 5, 10, 10);
      drawing.dispose();
    }
  }
}
