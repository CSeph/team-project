package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerCategoryCatalog;
import entity.location.TimeSpanLocation;
import entity.location.TriggerLocation;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.LocationBound;
import interface_adapter.timeline.TimelineController;
import interface_adapter.timeline.TimelineState;
import interface_adapter.timeline.TimelineViewModel;
import interface_adapter.timeline.WarningDetailsController;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Consolidated warnings for one movie, shown as timed events and a separate untimed list. */
public final class TriggerTimelinePanel extends UiTheme.RoundedPanel {
  private static final int GAP = 12;
  private static final Color TIMELINE_COLOR = new Color(118, 129, 145);
  private static final int FILTER_HEIGHT = 34;

  private final TimelineViewModel viewModel;
  private final TimelineController timelineController;
  private WarningDetailsController warningDetailsController;
  private WarningDetailsViewModel warningDetailsViewModel;
  private Runnable showWarningDetailsPage = () -> {};
  private final JLabel statusLabel = new JLabel(" ");
  private final JButton categoryFilterButton = new JButton();
  private final Set<TriggerCategory> selectedCategories = new LinkedHashSet<>();
  private final JPanel filtersPanel = new JPanel();
  private final JComboBox<String> severityFilter =
      new JComboBox<>(new String[] {"Any severity", "Low", "Medium", "High"});
  private final JComboBox<String> timeBoundFilter =
      new JComboBox<>(new String[] {"My profile", "Tightest", "Average", "Widest"});
  private final Set<TriggerCategory> knownCategories = new LinkedHashSet<>();
  private Set<TriggerCategory> profileCategories = Set.of();
  private final IdentityHashMap<ConsolidatedTriggerWarning, TriggerLocation> profileLocations =
      new IdentityHashMap<>();
  private final JPanel warningSections = new JPanel();
  private final JPanel untimedWarnings = new JPanel();
  private final JPanel providerWarningsBox =
      new UiTheme.RoundedPanel(
          new BorderLayout(GAP, GAP), UiTheme.PAGE, UiTheme.RADIUS, UiTheme.PAD);
  private final JPanel providerWarningCards = new JPanel();
  private final JLabel providerPageLabel = new JLabel(" ");
  private final JButton providerPrevious = new JButton("‹");
  private final JButton providerNext = new JButton("›");
  private final JButton toggleUntimed = new JButton("Hide");
  private String knownMediaId = "";
  // Set by every fresh load so the next result re-applies the signed-in user's profile filter.
  private volatile boolean resetFiltersOnNextResult;
  private String selectedTimeBound = "My profile";
  private boolean untimedExpanded = true;
  private boolean updatingFilters;
  private int providerPage;
  private static final int PROVIDER_REPORTS_PER_PAGE = 10;

  /** Builds the consolidated timeline and its collapsed filter controls. */
  public TriggerTimelinePanel(TimelineViewModel viewModel, TimelineController timelineController) {
    super(new BorderLayout(GAP, GAP), UiTheme.CARD, UiTheme.RADIUS, UiTheme.PAD);
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.timelineController =
        Objects.requireNonNull(timelineController, "timelineController must not be null");
    setName("triggerTimelinePanel");

    final JButton toggleFilters = new JButton("Show filters");
    toggleFilters.setName("toggleTimelineFilters");
    filtersPanel.setName("timelineFilters");
    filtersPanel.setLayout(new WrapLayout(FlowLayout.LEADING, 8, 6));
    filtersPanel.setOpaque(true);
    filtersPanel.setBackground(UiTheme.PAGE);
    filtersPanel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
    filtersPanel.setVisible(false);
    filtersPanel.add(
        filterLabel(
            "Trigger warning types",
            "Your saved trigger types are checked by default. Open the list to choose one or "
                + "more."));
    categoryFilterButton.setName("timelineWarningTypeFilter");
    categoryFilterButton.setFont(UiTheme.font(Font.PLAIN, 13f));
    categoryFilterButton.setPreferredSize(new Dimension(132, FILTER_HEIGHT));
    categoryFilterButton.addActionListener(event -> showCategoryPopup());
    UiTheme.flatButton(categoryFilterButton, UiTheme.NAVY, Color.WHITE);
    filtersPanel.add(categoryFilterButton);
    filtersPanel.add(
        filterLabel(
            "Minimum severity",
            "Show warnings at this severity or higher. Any severity includes every report."));
    severityFilter.setName("timelineSeverityFilter");
    styleFilterControl(severityFilter, 125);
    severityFilter.addActionListener(
        event -> {
          if (!updatingFilters) {
            applySelectedFilters();
          }
        });
    filtersPanel.add(severityFilter);
    filtersPanel.add(
        filterLabel(
            "Time bounds",
            "A bound is the estimated start-to-end range. Tightest narrows it, Average uses the "
                + "weighted middle, Widest covers all reports, and My profile follows your "
                + "sensitivity."));
    timeBoundFilter.setName("timelineTimeBoundFilter");
    styleFilterControl(timeBoundFilter, 115);
    filtersPanel.add(timeBoundFilter);
    final JButton clearFilters = new JButton("Clear filters");
    clearFilters.setName("clearTimelineFilters");
    clearFilters.addActionListener(event -> clearFilters());
    UiTheme.flatButton(clearFilters, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
    clearFilters.setPreferredSize(
        new Dimension(clearFilters.getPreferredSize().width, FILTER_HEIGHT));
    filtersPanel.add(clearFilters);
    timeBoundFilter.addActionListener(
        event -> {
          if (!updatingFilters) {
            selectedTimeBound = (String) timeBoundFilter.getSelectedItem();
            refresh();
          }
        });
    toggleFilters.addActionListener(
        event -> {
          final boolean showing = !filtersPanel.isVisible();
          filtersPanel.setVisible(showing);
          toggleFilters.setText(showing ? "Hide filters" : "Show filters");
          relayoutScrollHierarchy();
        });

    final JPanel header = new JPanel(new BorderLayout(GAP, 0));
    header.setOpaque(false);
    header.add(
        UiTheme.label("Trigger timeline", java.awt.Font.BOLD, 19f, UiTheme.NAVY),
        BorderLayout.WEST);
    header.add(
        UiTheme.flatButton(toggleFilters, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT), BorderLayout.EAST);
    final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
    top.setOpaque(false);
    top.add(header, BorderLayout.NORTH);
    top.add(filtersPanel, BorderLayout.CENTER);
    add(top, BorderLayout.NORTH);

    warningSections.setLayout(new GridBagLayout());
    warningSections.setOpaque(false);
    untimedWarnings.setLayout(new GridBagLayout());
    untimedWarnings.setOpaque(false);
    providerWarningCards.setLayout(new GridBagLayout());
    providerWarningCards.setOpaque(false);
    providerWarningsBox.setName("providerWarningsBox");
    final JPanel providerHeader = new JPanel(new BorderLayout());
    providerHeader.setOpaque(false);
    providerHeader.add(sectionTitle("Additional reports"), BorderLayout.WEST);
    final JLabel providerHint =
        UiTheme.label("All reports are shown here.", Font.PLAIN, 12f, UiTheme.MUTED);
    providerHeader.add(providerHint, BorderLayout.EAST);
    providerWarningsBox.add(providerHeader, BorderLayout.NORTH);
    providerWarningsBox.add(providerWarningCards, BorderLayout.CENTER);
    final JPanel providerFooter = new JPanel(new BorderLayout());
    providerFooter.setOpaque(false);
    final JPanel paging = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
    paging.setOpaque(false);
    providerPrevious.setName("providerReportsPrevious");
    providerNext.setName("providerReportsNext");
    UiTheme.flatButton(providerPrevious, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
    UiTheme.flatButton(providerNext, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
    providerPrevious.addActionListener(event -> changeProviderPage(-1));
    providerNext.addActionListener(event -> changeProviderPage(1));
    paging.add(providerPrevious);
    paging.add(providerPageLabel);
    paging.add(providerNext);
    providerFooter.add(paging, BorderLayout.CENTER);
    providerFooter.add(providerAttributionLabel(), BorderLayout.SOUTH);
    providerWarningsBox.add(providerFooter, BorderLayout.SOUTH);
    toggleUntimed.addActionListener(
        event -> {
          untimedExpanded = !untimedExpanded;
          untimedWarnings.setVisible(untimedExpanded);
          toggleUntimed.setText(untimedExpanded ? "Hide untimed" : "Show untimed");
          relayoutScrollHierarchy();
        });
    toggleUntimed.setText("Hide untimed");
    toggleUntimed.setPreferredSize(new Dimension(132, 34));
    toggleUntimed.setMinimumSize(toggleUntimed.getPreferredSize());
    toggleUntimed.setMaximumSize(toggleUntimed.getPreferredSize());
    add(warningSections, BorderLayout.CENTER);
    statusLabel.setForeground(UiTheme.MUTED);
    add(statusLabel, BorderLayout.SOUTH);
    this.viewModel.addListener(this::refresh);
    refresh();
  }

  static JLabel providerAttributionLabel() {
    final JLabel attribution =
        new JLabel(
            "<html><a href='https://www.doesthedogdie.com'>Powered by"
                + " DoesTheDogDie.com</a></html>");
    attribution.setName("doesTheDogDieAttribution");
    attribution.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    attribution.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent event) {
            if (Desktop.isDesktopSupported()) {
              try {
                Desktop.getDesktop().browse(URI.create("https://www.doesthedogdie.com"));
              } catch (java.io.IOException | UnsupportedOperationException exception) {
                // Keep the provider credit visible if this platform cannot open links.
              }
            }
          }
        });
    return attribution;
  }

  /** Connects the details controller used when a consolidated warning is opened. */
  public void setWarningDetailsController(
      WarningDetailsController controller, WarningDetailsViewModel detailsViewModel) {
    setWarningDetailsController(controller, detailsViewModel, () -> {});
  }

  /** Connects the details controller and the page navigation used to open its details. */
  public void setWarningDetailsController(
      WarningDetailsController controller,
      WarningDetailsViewModel detailsViewModel,
      Runnable openDetailsPage) {
    warningDetailsController = Objects.requireNonNull(controller);
    warningDetailsViewModel = Objects.requireNonNull(detailsViewModel);
    showWarningDetailsPage = Objects.requireNonNull(openDetailsPage);
  }

  private void openDetails(ConsolidatedTriggerWarning warning) {
    final WarningDetailsController controller = warningDetailsController;
    final WarningDetailsViewModel detailsViewModel = warningDetailsViewModel;
    if (controller == null || detailsViewModel == null) {
      return;
    }
    final var state = detailsViewModel.getState();
    state.setWarning(warning);
    state.setContributingEntries(List.of());
    state.setErrorMessage(null);
    state.setLoading(true);
    detailsViewModel.notifyStateChanged();
    showWarningDetailsPage.run();
    ForkJoinPool.commonPool()
        .execute(
            () -> {
              try {
                controller.openDetails(warning);
              } catch (RuntimeException exception) {
                final var failedState = detailsViewModel.getState();
                failedState.setLoading(false);
                failedState.setErrorMessage(
                    "The submitted reports could not be loaded. Please try again.");
                detailsViewModel.notifyStateChanged();
              }
            });
  }

  /** Loads the consolidated warnings for the selected movie. */
  public void showTimeline(String mediaId, String username) {
    resetFiltersOnNextResult = true;
    timelineController.loadTimeline(mediaId, username);
  }

  /** Selects every category and severity after a new report is submitted. */
  public void showAllWarnings() {
    final String mediaId = viewModel.getState().getMediaId();
    if (mediaId != null && !mediaId.isBlank()) {
      resetFiltersOnNextResult = false;
      selectAllWarningTypes();
    }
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
    final boolean newMovie = !knownMediaId.equals(state.getMediaId());
    final JViewport movieViewport =
        (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
    final Point previousScrollPosition =
        movieViewport == null || newMovie ? null : movieViewport.getViewPosition();
    warningSections.removeAll();
    if (state.isLoading()) {
      statusLabel.setText("Loading consolidated warnings...");
    } else if (state.getErrorMessage() != null) {
      statusLabel.setText(state.getErrorMessage());
    } else {
      statusLabel.setText(warningSummary(state));
    }

    final boolean loaded = !state.isLoading() && state.getErrorMessage() == null;
    final boolean resetFilters = newMovie || (loaded && resetFiltersOnNextResult);
    if (resetFilters && loaded) {
      resetFiltersOnNextResult = false;
    }
    if (newMovie) {
      knownMediaId = state.getMediaId();
      profileLocations.clear();
      providerPage = 0;
    }
    if (resetFilters) {
      profileCategories = state.getActiveCategories();
    }
    knownCategories.clear();
    knownCategories.addAll(TriggerCategoryCatalog.all());
    final List<ConsolidatedTriggerWarning> providerWarnings = new ArrayList<>();
    final List<ConsolidatedTriggerWarning> userWarnings = new ArrayList<>();
    for (ConsolidatedTriggerWarning warning : state.getWarnings()) {
      if (isProviderWarning(warning)) {
        providerWarnings.add(warning);
      } else {
        userWarnings.add(warning);
        knownCategories.add(warning.getCategory());
        profileLocations.putIfAbsent(warning, warning.getLocation());
        applyTimeBound(warning);
      }
    }
    if (resetFilters) {
      selectedCategories.clear();
      if (!profileCategories.isEmpty()) {
        selectedCategories.addAll(profileCategories);
      } else {
        selectedCategories.addAll(knownCategories);
      }
    }
    updateCategoryFilterButton();
    updatingFilters = true;
    try {
      severityFilter.setSelectedItem(
          state.getMinSeverity() == null
              ? "Any severity"
              : titleCase(state.getMinSeverity().name()));
    } finally {
      updatingFilters = false;
    }

    final List<ConsolidatedTriggerWarning> timed = new ArrayList<>();
    final List<ConsolidatedTriggerWarning> untimed = new ArrayList<>();
    for (ConsolidatedTriggerWarning warning : userWarnings) {
      if (warning.getLocation() instanceof TimeSpanLocation) {
        timed.add(warning);
      } else {
        untimed.add(warning);
      }
    }
    timed.sort(
        Comparator.comparingLong(
            warning -> ((TimeSpanLocation) warning.getLocation()).getStartMillis()));

    int sectionRow = 0;
    warningSections.add(sectionTitle("Timed triggers"), stackConstraints(sectionRow++, 0));
    final int hidden = Math.max(0, state.getTotalWarningCount() - state.getWarnings().size());
    if (loaded && hidden > 0) {
      warningSections.add(hiddenWarningsHint(hidden), stackConstraints(sectionRow++, GAP));
    }
    if (loaded && state.getWarnings().isEmpty() && state.getTotalWarningCount() == 0) {
      warningSections.add(
          sectionMessage(
              "<html>No one has reported a timed trigger for this movie yet, and Does the Dog"
                  + " Die has no reports for it. Use \"+ Add trigger warning\" to add"
                  + " the first one.</html>"),
          stackConstraints(sectionRow++, 0));
    } else if (timed.isEmpty()) {
      warningSections.add(
          sectionMessage("No timed triggers match these warning types."),
          stackConstraints(sectionRow++, 0));
    } else {
      for (int index = 0; index < timed.size(); index++) {
        warningSections.add(
            timedWarning(timed.get(index), index == 0, index == timed.size() - 1),
            stackConstraints(sectionRow++, 0));
      }
    }

    final JPanel untimedHeader = new JPanel(new BorderLayout(GAP, 0));
    untimedHeader.setOpaque(false);
    untimedHeader.add(sectionTitle("Untimed trigger warnings"), BorderLayout.WEST);
    toggleUntimed.setName("toggleUntimedWarnings");
    styleSectionToggle(toggleUntimed);
    untimedHeader.add(toggleUntimed, BorderLayout.EAST);
    warningSections.add(untimedHeader, stackConstraints(sectionRow++, GAP));
    untimedWarnings.removeAll();
    int untimedRow = 0;
    if (untimed.isEmpty()) {
      if (providerWarnings.isEmpty()) {
        untimedWarnings.add(
            sectionMessage("No untimed triggers match these warning types."),
            stackConstraints(untimedRow++, 0));
      }
    } else {
      for (ConsolidatedTriggerWarning warning : untimed) {
        untimedWarnings.add(warningCard(warning), stackConstraints(untimedRow++, 6));
      }
    }
    renderProviderReports(providerWarnings);
    if (!providerWarnings.isEmpty()) {
      untimedWarnings.add(
          providerWarningsBox, stackConstraints(untimedRow++, untimed.isEmpty() ? 0 : GAP));
    }
    untimedWarnings.setVisible(untimedExpanded);
    warningSections.add(untimedWarnings, stackConstraints(sectionRow++, 0));
    final JPanel spacer = new JPanel();
    spacer.setOpaque(false);
    final GridBagConstraints glue = stackConstraints(sectionRow, 0);
    glue.weighty = 1.0;
    glue.fill = GridBagConstraints.BOTH;
    warningSections.add(spacer, glue);
    relayoutScrollHierarchy();
    if (movieViewport != null && previousScrollPosition != null) {
      SwingUtilities.invokeLater(
          () -> {
            final Dimension extent = movieViewport.getExtentSize();
            final Dimension view = movieViewport.getViewSize();
            final int x =
                Math.min(previousScrollPosition.x, Math.max(0, view.width - extent.width));
            final int y =
                Math.min(previousScrollPosition.y, Math.max(0, view.height - extent.height));
            movieViewport.setViewPosition(new Point(x, y));
          });
    }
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

  private JPanel timedWarning(ConsolidatedTriggerWarning warning, boolean first, boolean last) {
    final JPanel row = new JPanel(new BorderLayout(8, 0));
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    row.setOpaque(false);
    final JPanel rail = new JPanel(new BorderLayout(4, 0));
    rail.setOpaque(false);
    final JLabel time =
        UiTheme.label(warning.getLocation().formatLocation(), Font.BOLD, 12f, UiTheme.NAVY);
    time.setName("timelineTime_" + warning.getId());
    time.setOpaque(true);
    time.setBackground(UiTheme.BLUE_SOFT);
    time.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
    time.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
    final Dimension timeSize = new Dimension(174, 30);
    time.setMinimumSize(timeSize);
    time.setPreferredSize(timeSize);
    time.setMaximumSize(timeSize);
    rail.add(time, BorderLayout.WEST);
    rail.add(new TimelineMarker(first, last), BorderLayout.CENTER);
    row.add(rail, BorderLayout.WEST);
    final JPanel cardSlot = new JPanel(new BorderLayout());
    cardSlot.setOpaque(false);
    cardSlot.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
    cardSlot.add(warningCard(warning), BorderLayout.CENTER);
    row.add(cardSlot, BorderLayout.CENTER);
    return row;
  }

  private JPanel warningCard(ConsolidatedTriggerWarning warning) {
    return warningCard(warning, false);
  }

  private JPanel warningCard(ConsolidatedTriggerWarning warning, boolean providerReport) {
    final JPanel card = new UiTheme.RoundedPanel(new BorderLayout(GAP, 4), UiTheme.ROW, 14, 10);
    card.setName((providerReport ? "providerWarning_" : "timelineWarning_") + warning.getId());
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    final String heading =
        providerReport
            ? warning.getCategory().getDisplayName()
                + " · "
                + titleCase(warning.getSeverity().name())
            : warning.getCategory().getDisplayName()
                + " · "
                + titleCase(warning.getSeverity().name())
                + " · "
                + warning.getConfidenceScore()
                + "% consolidation score";
    final JLabel title = UiTheme.label(heading, Font.BOLD, 14f, UiTheme.NAVY);
    title.setToolTipText(
        "A score based on report count, agreement between reports, and submitted reviews; "
            + "it is not a probability from Does the Dog Die.");
    card.add(title, BorderLayout.NORTH);
    final JTextArea description = new JTextArea(warning.getDescription());
    description.setFont(UiTheme.font(Font.PLAIN, 13f));
    description.setForeground(UiTheme.TEXT);
    description.setEditable(false);
    description.setFocusable(false);
    description.setLineWrap(true);
    description.setWrapStyleWord(true);
    description.setOpaque(false);
    card.add(description, BorderLayout.CENTER);
    if (!providerReport && hasUserSubmittedReport(warning)) {
      final JButton details = new JButton("Expand reports");
      details.addActionListener(event -> openDetails(warning));
      final JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 2));
      actionRow.setOpaque(false);
      actionRow.add(UiTheme.flatButton(details, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT));
      card.add(actionRow, BorderLayout.SOUTH);
    }
    return card;
  }

  private void renderProviderReports(List<ConsolidatedTriggerWarning> warnings) {
    final int pageCount =
        Math.max(1, (warnings.size() + PROVIDER_REPORTS_PER_PAGE - 1) / PROVIDER_REPORTS_PER_PAGE);
    providerPage = Math.min(providerPage, pageCount - 1);
    providerWarningCards.removeAll();
    final int from = providerPage * PROVIDER_REPORTS_PER_PAGE;
    final int to = Math.min(warnings.size(), from + PROVIDER_REPORTS_PER_PAGE);
    int row = 0;
    for (int index = from; index < to; index++) {
      providerWarningCards.add(
          warningCard(warnings.get(index), true), stackConstraints(row++, index == from ? 0 : 6));
    }
    providerPrevious.setEnabled(providerPage > 0);
    providerNext.setEnabled(providerPage + 1 < pageCount);
    providerPageLabel.setText(
        warnings.isEmpty() ? "0 reports" : (from + 1) + "–" + to + " of " + warnings.size());
    providerPageLabel.setName("providerPageLabel");
    providerWarningsBox.setVisible(!warnings.isEmpty());
    providerWarningCards.revalidate();
    providerWarningCards.repaint();
  }

  private void changeProviderPage(int direction) {
    providerPage = Math.max(0, providerPage + direction);
    refresh();
  }

  private static boolean isProviderWarning(ConsolidatedTriggerWarning warning) {
    return warning.getContributingWarningIds() != null
        && !warning.getContributingWarningIds().isEmpty()
        && warning.getContributingWarningIds().stream()
            .allMatch(id -> id != null && id.startsWith("external-"));
  }

  private static JLabel sectionTitle(String title) {
    final JLabel label = UiTheme.label(title, java.awt.Font.BOLD, 15f, UiTheme.NAVY);
    label.setBorder(BorderFactory.createEmptyBorder(2, 0, 8, 0));
    return label;
  }

  /** Tells the viewer that filters hide some reports, with one click to show them all. */
  private JPanel hiddenWarningsHint(int hidden) {
    final JPanel hint =
        new UiTheme.RoundedPanel(new BorderLayout(GAP, 0), UiTheme.BLUE_SOFT, 12, 10);
    hint.setName("hiddenWarningsHint");
    final String source = profileCategories.isEmpty() ? "your filters" : "your profile filter";
    hint.add(
        UiTheme.label(
            hidden + (hidden == 1 ? " warning is" : " warnings are") + " hidden by " + source + ".",
            java.awt.Font.PLAIN,
            13f,
            UiTheme.BLUE_TEXT),
        BorderLayout.CENTER);
    final JButton showAll = new JButton("Show all");
    showAll.setName("showAllWarnings");
    showAll.addActionListener(
        event -> {
          updatingFilters = true;
          severityFilter.setSelectedItem("Any severity");
          updatingFilters = false;
          selectAllWarningTypes();
        });
    hint.add(UiTheme.flatButton(showAll, UiTheme.CARD, UiTheme.BLUE), BorderLayout.EAST);
    return hint;
  }

  private static JLabel sectionMessage(String message) {
    final JLabel label = UiTheme.label(message, java.awt.Font.PLAIN, 13f, UiTheme.MUTED);
    label.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
    return label;
  }

  private static JPanel filterLabel(String title, String explanation) {
    final JPanel label = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 0));
    label.setOpaque(false);
    label.add(UiTheme.label(title, java.awt.Font.PLAIN, 13f, UiTheme.TEXT));
    label.add(helpLabel(explanation));
    // Same height as the controls, with the text vertically centred, so the row lines up.
    final JPanel row = new JPanel(new java.awt.GridBagLayout());
    row.setOpaque(false);
    row.add(label);
    row.setPreferredSize(new Dimension(label.getPreferredSize().width, FILTER_HEIGHT));
    return row;
  }

  /** Gives every filter control the same height, font, and white face. */
  private static void styleFilterControl(JComponent control, int width) {
    control.setFont(UiTheme.font(Font.PLAIN, 13f));
    control.setBackground(Color.WHITE);
    control.setForeground(UiTheme.NAVY);
    control.setPreferredSize(new Dimension(width, FILTER_HEIGHT));
  }

  private static JLabel helpLabel(String explanation) {
    final JLabel help = new JLabel(" (?)");
    help.setFont(new Font("Arial", Font.PLAIN, 12));
    help.setForeground(Color.BLUE);
    help.setToolTipText("<html>" + explanation + "</html>");
    help.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    help.getAccessibleContext().setAccessibleName("Filter help");
    help.getAccessibleContext().setAccessibleDescription(explanation);
    return help;
  }

  private static void styleSectionToggle(JButton button) {
    button.setFont(new Font("Arial", Font.PLAIN, 13));
    button.setForeground(UiTheme.BLUE_TEXT);
    button.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 4));
    button.setContentAreaFilled(false);
    button.setFocusPainted(false);
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
  }

  private void showCategoryPopup() {
    final JPopupMenu popup = new JPopupMenu();
    popup.setName("timelineWarningTypePopup");
    final JPanel content = new JPanel(new BorderLayout(6, 6));
    content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    content.setBackground(UiTheme.CARD);
    final JTextField search = new JTextField(22);
    search.setName("timelineWarningTypeSearch");
    search.setToolTipText("Type to find warning types");
    content.add(search, BorderLayout.NORTH);
    final JPanel options = new JPanel();
    options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
    options.setBackground(UiTheme.CARD);
    final List<JCheckBox> checks = new ArrayList<>();
    final List<TriggerCategory> categories = new ArrayList<>(knownCategories);
    categories.sort(
        Comparator.comparing(
                (TriggerCategory category) -> !"other".equalsIgnoreCase(category.getName()))
            .thenComparing(
                category -> category.getDisplayName().toLowerCase(java.util.Locale.ROOT)));
    for (TriggerCategory category : categories) {
      final JCheckBox check = new JCheckBox(category.getDisplayName());
      check.setName("warningType_" + category.getName());
      check.setOpaque(false);
      check.setSelected(selectedCategories.contains(category));
      check.setAlignmentX(Component.LEFT_ALIGNMENT);
      check.addActionListener(
          event -> {
            final Set<TriggerCategory> selection = new LinkedHashSet<>();
            for (int index = 0; index < checks.size(); index++) {
              if (checks.get(index).isSelected()) {
                selection.add(categories.get(index));
              }
            }
            if (selection.isEmpty()) {
              check.setSelected(true);
              selection.add(category);
            }
            selectedCategories.clear();
            selectedCategories.addAll(selection);
            updateCategoryFilterButton();
            applySelectedFilters();
          });
      checks.add(check);
      options.add(check);
    }
    final JScrollPane scroll = new JScrollPane(options);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.setPreferredSize(
        new Dimension(290, Math.min(280, Math.max(96, categories.size() * 30))));
    content.add(scroll, BorderLayout.CENTER);
    final JPanel selectionActions = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    selectionActions.setOpaque(false);
    final JButton selectAll = new JButton("Select all");
    selectAll.setName("selectAllWarningTypes");
    final JButton deselectAll = new JButton("Deselect all");
    deselectAll.setName("deselectAllWarningTypes");
    UiTheme.flatButton(selectAll, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
    UiTheme.flatButton(deselectAll, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT);
    selectAll.addActionListener(
        event -> {
          for (JCheckBox check : checks) {
            check.setSelected(true);
          }
          selectedCategories.clear();
          selectedCategories.addAll(categories);
          updateCategoryFilterButton();
          applySelectedFilters();
        });
    deselectAll.addActionListener(
        event -> {
          for (JCheckBox check : checks) {
            check.setSelected(false);
          }
          selectedCategories.clear();
          updateCategoryFilterButton();
          applySelectedFilters();
        });
    selectionActions.add(selectAll);
    selectionActions.add(deselectAll);
    content.add(selectionActions, BorderLayout.SOUTH);
    search
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              private void filter() {
                final String query = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
                for (int index = 0; index < checks.size(); index++) {
                  checks
                      .get(index)
                      .setVisible(
                          categories
                              .get(index)
                              .getDisplayName()
                              .toLowerCase(java.util.Locale.ROOT)
                              .contains(query));
                }
                options.revalidate();
                options.repaint();
              }

              @Override
              public void insertUpdate(DocumentEvent event) {
                filter();
              }

              @Override
              public void removeUpdate(DocumentEvent event) {
                filter();
              }

              @Override
              public void changedUpdate(DocumentEvent event) {
                filter();
              }
            });
    popup.add(content);
    popup.show(categoryFilterButton, 0, categoryFilterButton.getHeight());
    SwingUtilities.invokeLater(search::requestFocusInWindow);
  }

  private void applySelectedFilters() {
    applySelectedFilters(Set.copyOf(selectedCategories));
  }

  private void applySelectedFilters(Set<TriggerCategory> categories) {
    final String selectedSeverity = (String) severityFilter.getSelectedItem();
    final SeverityThreshold minSeverity =
        selectedSeverity == null || "Any severity".equals(selectedSeverity)
            ? null
            : SeverityThreshold.valueOf(selectedSeverity.toUpperCase());
    applyFilter(categories, minSeverity);
  }

  private void clearFilters() {
    selectedCategories.clear();
    if (profileCategories.isEmpty()) {
      selectedCategories.addAll(knownCategories);
    } else {
      selectedCategories.addAll(profileCategories);
    }
    updatingFilters = true;
    severityFilter.setSelectedItem("Any severity");
    timeBoundFilter.setSelectedItem("My profile");
    selectedTimeBound = "My profile";
    updatingFilters = false;
    updateCategoryFilterButton();
    applySelectedFilters();
  }

  private void selectAllWarningTypes() {
    selectedCategories.clear();
    selectedCategories.addAll(knownCategories);
    updateCategoryFilterButton();
    applyFilter(Set.copyOf(selectedCategories), null);
  }

  private void updateCategoryFilterButton() {
    if (selectedCategories.isEmpty()) {
      categoryFilterButton.setText("0 selected  ▾");
    } else if (selectedCategories.size() == knownCategories.size()) {
      categoryFilterButton.setText("All selected  ▾");
    } else {
      categoryFilterButton.setText(selectedCategories.size() + " selected  ▾");
    }
  }

  private static String warningSummary(TimelineState state) {
    final List<ConsolidatedTriggerWarning> warnings = state.getWarnings();
    final long providerCount =
        warnings.stream().filter(TriggerTimelinePanel::isProviderWarning).count();
    final long visibleUserCount = warnings.size() - providerCount;
    final long visibleTypeCount =
        warnings.stream()
            .filter(warning -> !isProviderWarning(warning))
            .map(ConsolidatedTriggerWarning::getCategory)
            .distinct()
            .count();
    final int totalWarnings = Math.max(state.getTotalWarningCount(), warnings.size());
    final int totalUserWarnings = Math.max(0, totalWarnings - (int) providerCount);
    final int totalTypes = Math.max(state.getTotalWarningTypeCount(), (int) visibleTypeCount);
    if (totalWarnings == 0) {
      return "No trigger warnings are available for this movie.";
    }
    final String filteredSummary =
        visibleUserCount == 0 && totalUserWarnings > 0
            ? "No user reports match the selected filters"
            : "Showing "
                + visibleUserCount
                + " of "
                + totalUserWarnings
                + " user reports across "
                + visibleTypeCount
                + " of "
                + totalTypes
                + " warning types";
    return filteredSummary
        + (providerCount == 0
            ? "."
            : ". " + providerCount + " additional reports below are not filtered.");
  }

  private static boolean hasUserSubmittedReport(ConsolidatedTriggerWarning warning) {
    return warning.getContributingWarningIds() != null
        && warning.getContributingWarningIds().stream()
            .anyMatch(id -> id != null && !id.startsWith("external-"));
  }

  private static String titleCase(String value) {
    return value.substring(0, 1) + value.substring(1).toLowerCase();
  }

  private static GridBagConstraints stackConstraints(int row, int topInset) {
    final GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = row;
    constraints.weightx = 1.0;
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.anchor = GridBagConstraints.NORTH;
    constraints.insets = new Insets(topInset, 0, 0, 0);
    return constraints;
  }

  private void relayoutScrollHierarchy() {
    warningSections.revalidate();
    warningSections.repaint();
    revalidate();
    repaint();
    SwingUtilities.invokeLater(
        () -> {
          warningSections.revalidate();
          revalidate();
          final Container parent = getParent();
          if (parent instanceof JComponent) {
            ((JComponent) parent).revalidate();
            parent.repaint();
          }
          final Container viewport = SwingUtilities.getAncestorOfClass(JViewport.class, this);
          if (viewport instanceof JComponent) {
            ((JComponent) viewport).revalidate();
            viewport.repaint();
          }
        });
  }

  /** One dot on the timeline; the line starts at the first dot and ends at the last one. */
  private static final class TimelineMarker extends JPanel {
    private final boolean first;
    private final boolean last;

    private TimelineMarker(boolean first, boolean last) {
      this.first = first;
      this.last = last;
      setOpaque(false);
      setPreferredSize(new java.awt.Dimension(22, 24));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      final Graphics2D drawing = (Graphics2D) graphics.create();
      drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      final int x = getWidth() / 2;
      final int center = 13;
      drawing.setColor(TIMELINE_COLOR);
      if (!first) {
        drawing.drawLine(x, 0, x, center - 5);
      }
      if (!last) {
        drawing.drawLine(x, center + 5, x, getHeight());
      }
      drawing.fillOval(x - 5, center - 5, 10, 10);
      drawing.dispose();
    }
  }
}
