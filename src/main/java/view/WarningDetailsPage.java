package view;

import entity.review.WarningReview;
import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.timeline.WarningDetailsState;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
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
  private final JPanel reports = new JPanel();
  private final JScrollPane detailsScroll;
  private final Runnable refreshListener = this::refresh;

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
    details.add(buildHeader(), BorderLayout.NORTH);

    final JPanel content = new JPanel();
    content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
    content.setBackground(UiTheme.PAGE);
    content.setBorder(BorderFactory.createEmptyBorder(0, 0, GAP, 0));
    content.add(buildSummary());
    content.add(Box.createVerticalStrut(GAP));
    content.add(buildReports());
    content.add(Box.createVerticalGlue());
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

  private JPanel buildHeader() {
    final JPanel header = new JPanel(new BorderLayout(GAP, 0));
    header.setOpaque(false);
    header.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, 0, GAP));
    final JPanel titles = new JPanel();
    titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
    titles.setOpaque(false);
    detailsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
    detailsSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
    titles.add(detailsTitle);
    titles.add(Box.createVerticalStrut(4));
    titles.add(detailsSubtitle);
    header.add(titles, BorderLayout.CENTER);

    final JButton backToMovie = new JButton("Back to movie");
    backToMovie.setName("warningDetailsBack");
    backToMovie.addActionListener(event -> back.run());
    final JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
    actions.setOpaque(false);
    actions.add(UiTheme.flatButton(backToMovie, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT));
    header.add(actions, BorderLayout.EAST);
    return header;
  }

  private JPanel buildSummary() {
    final JPanel card = UiTheme.card(new BorderLayout(GAP, 8));
    card.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(GAP, GAP, 0, GAP),
            BorderFactory.createEmptyBorder(UiTheme.PAD, UiTheme.PAD, UiTheme.PAD, UiTheme.PAD)));
    summary.setEditable(false);
    summary.setFocusable(false);
    summary.setLineWrap(true);
    summary.setWrapStyleWord(true);
    summary.setOpaque(false);
    summary.setForeground(UiTheme.TEXT);
    summary.setFont(UiTheme.font(Font.PLAIN, 14f));
    card.add(summary, BorderLayout.CENTER);
    return card;
  }

  private JPanel buildReports() {
    final JPanel section = new JPanel();
    section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
    section.setOpaque(false);
    section.setBorder(BorderFactory.createEmptyBorder(0, GAP, 0, GAP));
    reports.setLayout(new BoxLayout(reports, BoxLayout.Y_AXIS));
    reports.setOpaque(false);
    section.add(reports);
    return section;
  }

  /** Shows the details list again, for example when a new consolidated warning is opened. */
  public void showDetails() {
    cards.show(deck, DETAILS_CARD);
    detailsScroll.getViewport().setViewPosition(new Point());
    revalidate();
    repaint();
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
    if (state.isLoading()) {
      detailsTitle.setText("Loading warning details…");
      detailsSubtitle.setText("Contributing reports");
      summary.setText(
          warning == null
              ? ""
              : warning.getCategory().getDisplayName()
                  + "\nSeverity: "
                  + warning.getSeverity()
                  + "\nLocation: "
                  + warning.getLocation().formatLocation()
                  + "\n\n"
                  + warning.getDescription());
      reports.add(message("Loading submitted reports…"));
    } else if (state.getErrorMessage() != null) {
      detailsTitle.setText("Warning details unavailable");
      detailsSubtitle.setText("Contributing reports");
      summary.setText(state.getErrorMessage());
      reports.add(message("No reports could be loaded."));
    } else if (warning != null) {
      detailsTitle.setText(warning.getCategory().getDisplayName());
      detailsSubtitle.setText(
          warning.getConfidenceScore()
              + "% consolidation score · "
              + entries.size()
              + (entries.size() == 1 ? " report" : " reports"));
      summary.setText(
          "Severity: "
              + warning.getSeverity()
              + "\nLocation: "
              + warning.getLocation().formatLocation()
              + "\n\n"
              + warning.getDescription());
      if (entries.isEmpty()) {
        reports.add(message("No contributing reports are available."));
      } else {
        for (TriggerWarningEntry entry : entries) {
          reports.add(reportCard(entry));
          reports.add(Box.createVerticalStrut(10));
        }
        reports.add(TriggerTimelinePanel.providerAttributionLabel());
      }
    } else {
      detailsTitle.setText("Trigger warning details");
      detailsSubtitle.setText("Contributing reports");
      summary.setText("");
      reports.add(message("Choose a warning to see its contributing reports."));
    }
    reports.revalidate();
    reports.repaint();
    revalidate();
    repaint();
  }

  private JPanel reportCard(TriggerWarningEntry entry) {
    final JPanel card =
        new UiTheme.RoundedPanel(new BorderLayout(GAP, 8), UiTheme.ROW, 14, UiTheme.PAD);
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    card.setName("contributingReport_" + entry.getId());

    final JPanel heading = new JPanel();
    heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
    heading.setOpaque(false);
    final JLabel source = UiTheme.label(sourceLabel(entry), Font.BOLD, 14f, UiTheme.NAVY);
    source.setAlignmentX(Component.LEFT_ALIGNMENT);
    final JLabel facts =
        UiTheme.label(
            entry.getCategory().getDisplayName()
                + " · "
                + entry.getSeverity()
                + " · "
                + entry.getLocation().formatLocation(),
            Font.PLAIN,
            13f,
            UiTheme.MUTED);
    facts.setAlignmentX(Component.LEFT_ALIGNMENT);
    heading.add(source);
    heading.add(Box.createVerticalStrut(2));
    heading.add(facts);
    card.add(heading, BorderLayout.NORTH);

    final JTextArea description = new JTextArea(entry.getDescription());
    description.setEditable(false);
    description.setFocusable(false);
    description.setLineWrap(true);
    description.setWrapStyleWord(true);
    description.setOpaque(false);
    description.setForeground(UiTheme.TEXT);
    description.setFont(UiTheme.font(Font.PLAIN, 13f));
    card.add(description, BorderLayout.CENTER);

    final JPanel footer = new JPanel();
    footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
    footer.setOpaque(false);
    final JLabel reviews = UiTheme.label(reviewSummary(entry), Font.PLAIN, 12f, UiTheme.MUTED);
    reviews.setAlignmentX(Component.LEFT_ALIGNMENT);
    footer.add(reviews);
    if (canReviewReport(entry)) {
      final String userId = currentUserId.get();
      if (userId != null && hasReviewed(entry, userId)) {
        footer.add(Box.createVerticalStrut(6));
        footer.add(
            UiTheme.label("You already reviewed this report.", Font.PLAIN, 12f, UiTheme.BLUE_TEXT));
      } else if (Boolean.TRUE.equals(signedIn.get())) {
        final JButton review = new JButton("Review this report");
        review.setName("reviewReport-" + entry.getId());
        review.addActionListener(event -> openReview(entry));
        final JPanel action = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 4));
        action.setOpaque(false);
        action.add(UiTheme.flatButton(review, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT));
        footer.add(Box.createVerticalStrut(4));
        footer.add(action);
      } else {
        footer.add(Box.createVerticalStrut(6));
        footer.add(UiTheme.label("Sign in to review this report.", Font.PLAIN, 12f, UiTheme.MUTED));
      }
    }
    card.add(footer, BorderLayout.SOUTH);
    card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
    return card;
  }

  private void openReview(TriggerWarningEntry entry) {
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
        ? "Does the Dog Die report"
        : "Viewer submitted report";
  }

  private static JLabel message(String text) {
    final JLabel label = UiTheme.label(text, Font.PLAIN, 13f, UiTheme.MUTED);
    label.setBorder(BorderFactory.createEmptyBorder(4, 2, 8, 2));
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    return label;
  }

  private static String reviewSummary(TriggerWarningEntry entry) {
    final List<String> reviews = new ArrayList<>();
    for (WarningReview review : entry.getReviews()) {
      final List<String> ratings = new ArrayList<>();
      if (review.getStartTiming() != null) {
        ratings.add("start " + review.getStartTiming());
      }
      if (review.getEndTiming() != null) {
        ratings.add("end " + review.getEndTiming());
      }
      if (review.getDescriptionAccuracy() != null) {
        ratings.add("description " + review.getDescriptionAccuracy());
      }
      if (review.getSeverityAccuracy() != null) {
        ratings.add("severity " + review.getSeverityAccuracy());
      }
      if (!ratings.isEmpty()) {
        reviews.add(String.join(", ", ratings));
      }
    }
    return reviews.isEmpty()
        ? "No attached review details."
        : "Attached reviews: " + String.join("; ", reviews);
  }
}
