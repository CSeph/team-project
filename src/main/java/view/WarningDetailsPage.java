package view;

import entity.SeverityThreshold;
import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.timeline.WarningDetailsState;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultCaret;
import view.CommunityWarningsView.AccuracyReviewAction;

/**
 * Full-page presentation of UC 8 details and the review form for one contributing report.
 *
 * <p>The page is a regular card in the application's {@link CardLayout}; it never opens a modal
 * window. The details list and the individual-report review form swap inside this page.
 */
public final class WarningDetailsPage extends JPanel {
  private static final int GAP = 16;
  private static final String DETAILS_CARD = "details";
  private static final String REVIEW_CARD = "review";
  private static final Color HIGH_SOFT = new Color(253, 232, 232);
  private static final Color MEDIUM_TEXT = new Color(161, 98, 7);
  private static final Color MEDIUM_SOFT = new Color(254, 243, 219);

  private final WarningDetailsViewModel viewModel;
  private final Supplier<Boolean> signedIn;
  private final Supplier<String> currentUserId;
  private final AccuracyReviewAction submitAccuracy;
  private final Runnable back;
  private final CardLayout cards = new CardLayout();
  private final JPanel deck = new JPanel(cards);
  private final JPanel details = new JPanel(new BorderLayout(GAP, GAP));
  private final JTextArea summary = new JTextArea();
  private final JLabel detailsTitle =
      UiTheme.label("Trigger warning details", Font.BOLD, 26f, UiTheme.NAVY);
  private final JLabel detailsSubtitle =
      UiTheme.label("Contributing reports", Font.PLAIN, 13f, UiTheme.MUTED);
  private final JPanel summaryFacts = pillRow();
  private final JLabel reportsHeading =
      UiTheme.label("Contributing reports", Font.BOLD, 17f, UiTheme.NAVY);
  private final JPanel reports = new JPanel(new GridBagLayout());
  private final JScrollPane detailsScroll;
  private final Runnable refreshListener = this::refresh;
  private Consumer<String> reportDetailsAction;

  /**
   * Builds the details page and starts observing the warning details view model.
   *
   * @param viewModel observable warning details state
   * @param signedIn reports whether the current visitor can submit a review
   * @param currentUserId supplies the signed-in user's identifier, or {@code null}
   * @param submitAccuracy submits the selected ratings for one individual report
   * @param back returns to the movie page
   */
  public WarningDetailsPage(
      WarningDetailsViewModel viewModel,
      Supplier<Boolean> signedIn,
      Supplier<String> currentUserId,
      AccuracyReviewAction submitAccuracy,
      Runnable back) {
    super(new BorderLayout());
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.signedIn = Objects.requireNonNull(signedIn, "signedIn must not be null");
    this.currentUserId = Objects.requireNonNull(currentUserId, "currentUserId must not be null");
    this.submitAccuracy = submitAccuracy;
    this.back = Objects.requireNonNull(back, "back must not be null");

    setName("warningDetailsPage");
    setBackground(UiTheme.PAGE);
    deck.setOpaque(false);
    details.setOpaque(false);
    summaryFacts.setOpaque(false);
    reports.setOpaque(false);

    final JButton backToMovie = new JButton("← Back to movie");
    backToMovie.setName("warningDetailsBack");
    backToMovie.addActionListener(event -> back.run());
    add(
        new TopBar(
            "Trigger Warning",
            UiTheme.flatButton(backToMovie, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT)),
        BorderLayout.NORTH);

    // One column that always matches the window width, so text wraps instead of overflowing.
    final JPanel content = new WidthTrackingPanel();
    content.setBackground(UiTheme.PAGE);
    content.setBorder(BorderFactory.createEmptyBorder(20, 28, 24, 28));
    final JPanel titles = new JPanel();
    titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
    titles.setOpaque(false);
    titles.add(detailsTitle);
    titles.add(Box.createVerticalStrut(4));
    titles.add(detailsSubtitle);
    addRow(content, titles, 0, 14);
    addRow(content, buildSummary(), 1, 22);
    addRow(content, reportsHeading, 2, 10);
    addRow(content, reports, 3, 0);
    final GridBagConstraints filler = row(4, 0);
    filler.weighty = 1;
    content.add(Box.createGlue(), filler);
    detailsScroll = new JScrollPane(content);
    detailsScroll.setBorder(BorderFactory.createEmptyBorder());
    detailsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    detailsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
    detailsScroll.getViewport().setBackground(UiTheme.PAGE);
    detailsScroll.getVerticalScrollBar().setUnitIncrement(18);
    details.add(detailsScroll, BorderLayout.CENTER);

    deck.add(details, DETAILS_CARD);
    add(deck, BorderLayout.CENTER);
    this.viewModel.addListener(refreshListener);
    refresh();
  }

  private JPanel buildSummary() {
    final JPanel card = UiTheme.card(new BorderLayout(0, 10));
    final JLabel heading = UiTheme.label("CONSOLIDATED WARNING", Font.BOLD, 11f, UiTheme.MUTED);
    final JPanel top = new JPanel(new BorderLayout(0, 8));
    top.setOpaque(false);
    top.add(heading, BorderLayout.NORTH);
    top.add(summaryFacts, BorderLayout.CENTER);
    card.add(top, BorderLayout.NORTH);
    // Setting text would otherwise scroll the page to the caret instead of the top.
    ((DefaultCaret) summary.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
    summary.setEditable(false);
    summary.setFocusable(false);
    summary.setLineWrap(true);
    summary.setWrapStyleWord(true);
    summary.setOpaque(false);
    summary.setForeground(UiTheme.TEXT);
    summary.setFont(UiTheme.font(Font.PLAIN, 13f));
    card.add(summary, BorderLayout.CENTER);
    return card;
  }

  /** Shows the details list again, for example when a new consolidated warning is opened. */
  public void showDetails() {
    cards.show(deck, DETAILS_CARD);
    detailsScroll.getViewport().setViewPosition(new Point());
    revalidate();
    repaint();
  }

  /**
   * Connects contributing user reports to the existing individual warning details screen.
   *
   * @param action opens the selected raw report ID with its author and owner-only actions
   */
  public void setReportDetailsAction(Consumer<String> action) {
    reportDetailsAction = Objects.requireNonNull(action, "action must not be null");
    refresh();
  }

  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final WarningDetailsState state = viewModel.getState();
    final ConsolidatedTriggerWarning warning = state.getWarning();
    final List<TriggerWarningEntry> entries = state.getContributingEntries();
    reports.removeAll();
    summaryFacts.removeAll();
    reportsHeading.setText("Contributing reports");
    if (state.isLoading()) {
      detailsTitle.setText("Loading warning details…");
      detailsSubtitle.setText("Fetching every report behind this warning");
      if (warning != null) {
        addFacts(warning);
      }
      summary.setText(warning == null ? "" : warning.getDescription());
      addReport(message("Loading submitted reports…"), 0);
    } else if (state.getErrorMessage() != null) {
      detailsTitle.setText("Warning details unavailable");
      detailsSubtitle.setText("Go back to the movie and try again");
      summary.setText(state.getErrorMessage());
      addReport(message("No reports could be loaded."), 0);
    } else if (warning != null) {
      detailsTitle.setText(warning.getCategory().getDisplayName());
      detailsSubtitle.setText(
          "Consolidated from "
              + entries.size()
              + (entries.size() == 1 ? " report" : " reports")
              + " · "
              + warning.getConfidenceScore()
              + "% consolidation score");
      addFacts(warning);
      summary.setText(warning.getDescription());
      reportsHeading.setText("Contributing reports (" + entries.size() + ")");
      if (entries.isEmpty()) {
        addReport(message("No contributing reports are available."), 0);
      } else {
        int index = 0;
        for (TriggerWarningEntry entry : entries) {
          addReport(reportCard(entry), index++);
        }
        addReport(TriggerTimelinePanel.providerAttributionLabel(), index);
      }
    } else {
      detailsTitle.setText("Trigger warning details");
      detailsSubtitle.setText("Contributing reports");
      summary.setText("");
      addReport(message("Choose a warning to see its contributing reports."), 0);
    }
    reports.revalidate();
    reports.repaint();
    revalidate();
    repaint();
  }

  private JPanel reportCard(TriggerWarningEntry entry) {
    final JPanel card = UiTheme.card(new BorderLayout(0, 12));
    card.setName("contributingReport_" + entry.getId());

    final JPanel tags = pillRow();
    final boolean provider = !canReviewReport(entry);
    tags.add(
        UiTheme.pill(
            sourceLabel(entry),
            provider ? UiTheme.GREEN : UiTheme.BLUE_TEXT,
            provider ? UiTheme.GREEN_SOFT : UiTheme.BLUE_SOFT));
    tags.add(severityPill(entry.getSeverity()));
    final JPanel top = new JPanel(new BorderLayout(GAP, 0));
    top.setOpaque(false);
    top.add(tags, BorderLayout.CENTER);
    top.add(
        UiTheme.label(entry.getLocation().formatLocation(), Font.BOLD, 13f, UiTheme.TEXT),
        BorderLayout.EAST);
    card.add(top, BorderLayout.NORTH);

    // Set the text after the caret policy, or the area scrolls the page to its caret.
    final JTextArea description = new JTextArea();
    ((DefaultCaret) description.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
    description.setText(entry.getDescription());
    description.setEditable(false);
    description.setFocusable(false);
    description.setLineWrap(true);
    description.setWrapStyleWord(true);
    description.setOpaque(false);
    description.setForeground(UiTheme.TEXT);
    description.setFont(UiTheme.font(Font.PLAIN, 15f));
    card.add(description, BorderLayout.CENTER);

    final JPanel footer = new JPanel(new BorderLayout(GAP, 0));
    footer.setOpaque(false);
    footer.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.ROW),
            BorderFactory.createEmptyBorder(10, 0, 0, 0)));
    footer.add(
        UiTheme.label(reviewSummary(entry), Font.PLAIN, 12f, UiTheme.MUTED), BorderLayout.CENTER);
    if (canReviewReport(entry)) {
      final String userId = currentUserId.get();
      if (reportDetailsAction != null) {
        final JPanel actions = pillRow();
        if (userId != null && hasReviewed(entry, userId)) {
          actions.add(UiTheme.label("✓ You reviewed this report", Font.BOLD, 12f, UiTheme.GREEN));
        }
        final JButton open = new JButton("View report details");
        open.setName("viewReportDetails-" + entry.getId());
        open.addActionListener(event -> openReview(entry));
        actions.add(UiTheme.flatButton(open, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT));
        footer.add(actions, BorderLayout.EAST);
      } else if (userId != null && hasReviewed(entry, userId)) {
        footer.add(
            UiTheme.label("✓ You reviewed this report", Font.BOLD, 12f, UiTheme.GREEN),
            BorderLayout.EAST);
      } else if (Boolean.TRUE.equals(signedIn.get())) {
        final JButton review = new JButton("Review this report");
        review.setName("reviewReport-" + entry.getId());
        review.addActionListener(event -> openReview(entry));
        footer.add(
            UiTheme.flatButton(review, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT), BorderLayout.EAST);
      } else {
        footer.add(
            UiTheme.label("Sign in to review this report", Font.PLAIN, 12f, UiTheme.MUTED),
            BorderLayout.EAST);
      }
    }
    card.add(footer, BorderLayout.SOUTH);
    return card;
  }

  private void addFacts(ConsolidatedTriggerWarning warning) {
    summaryFacts.add(severityPill(warning.getSeverity()));
    summaryFacts.add(
        UiTheme.pill(warning.getLocation().formatLocation(), UiTheme.TEXT, UiTheme.ROW));
    summaryFacts.add(
        UiTheme.pill(
            warning.getConfidenceScore() + "% match", UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT));
  }

  /** A left-aligned row of pills with an 8 px gap between them and none before the first. */
  private static JPanel pillRow() {
    final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
    row.setOpaque(false);
    row.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
    return row;
  }

  private void addReport(Component component, int index) {
    reports.add(component, row(index, 12));
  }

  private static void addRow(JPanel parent, Component component, int index, int below) {
    parent.add(component, row(index, below));
  }

  private static GridBagConstraints row(int index, int below) {
    final GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = index;
    constraints.weightx = 1;
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.anchor = GridBagConstraints.NORTHWEST;
    constraints.insets = new Insets(0, 0, below, 0);
    return constraints;
  }

  private static JLabel severityPill(SeverityThreshold severity) {
    if (severity == SeverityThreshold.HIGH) {
      return UiTheme.pill("High severity", UiTheme.ERROR, HIGH_SOFT);
    }
    if (severity == SeverityThreshold.MEDIUM) {
      return UiTheme.pill("Medium severity", MEDIUM_TEXT, MEDIUM_SOFT);
    }
    return UiTheme.pill(readable(severity) + " severity", UiTheme.GREEN, UiTheme.GREEN_SOFT);
  }

  /** Turns an enum constant such as {@code TOO_EARLY} into "Too early". */
  static String readable(Enum<?> value) {
    if (value == null) {
      return "";
    }
    final String words = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    return Character.toUpperCase(words.charAt(0)) + words.substring(1);
  }

  private void openReview(TriggerWarningEntry entry) {
    if (reportDetailsAction != null) {
      reportDetailsAction.accept(entry.getId());
      return;
    }
    final WarningDetailsView form =
        new WarningDetailsView(
            () -> cards.show(deck, DETAILS_CARD),
            Boolean.TRUE.equals(signedIn.get()),
            submitAccuracy);
    form.display(entry, OptionalInt.empty());
    if (deck.getComponentCount() > 1) {
      deck.remove(1);
    }
    deck.add(form, REVIEW_CARD);
    cards.show(deck, REVIEW_CARD);
    deck.revalidate();
    deck.repaint();
  }

  static boolean canReviewReport(TriggerWarningEntry entry) {
    return entry != null && "community".equalsIgnoreCase(entry.getSource());
  }

  private static boolean hasReviewed(TriggerWarningEntry entry, String userId) {
    for (WarningReview review : entry.getReviews()) {
      if (userId.equals(review.getReviewerId())) {
        return true;
      }
    }
    return false;
  }

  private static String sourceLabel(TriggerWarningEntry entry) {
    return "doesthedogdie".equalsIgnoreCase(entry.getSource())
        ? "Does the Dog Die"
        : "Viewer report";
  }

  private static JLabel message(String text) {
    final JLabel label = UiTheme.label(text, Font.PLAIN, 13f, UiTheme.MUTED);
    label.setBorder(BorderFactory.createEmptyBorder(4, 2, 8, 2));
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    return label;
  }

  private static String reviewSummary(TriggerWarningEntry entry) {
    final List<String> ratings = new ArrayList<>();
    for (WarningReview review : entry.getReviews()) {
      addRating(ratings, "start", review.getStartTiming());
      addRating(ratings, "end", review.getEndTiming());
      addRating(ratings, "description", review.getDescriptionAccuracy());
      addRating(ratings, "severity", review.getSeverityAccuracy());
    }
    final int count = entry.getReviews().size();
    if (count == 0) {
      return "No reviews yet";
    }
    return count
        + (count == 1 ? " review" : " reviews")
        + (ratings.isEmpty() ? "" : " · " + String.join(" · ", ratings));
  }

  private static void addRating(List<String> ratings, String field, Enum<?> value) {
    if (value != null) {
      ratings.add(field + " " + readable(value).toLowerCase(Locale.ROOT));
    }
  }

  /** A column panel that always fills the scroll pane's width so long text wraps. */
  private static final class WidthTrackingPanel extends JPanel implements Scrollable {
    private static final long serialVersionUID = 1L;

    WidthTrackingPanel() {
      super(new GridBagLayout());
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
      return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
      return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }
}
