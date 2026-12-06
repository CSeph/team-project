package view;

import entity.warning.ConsolidatedTriggerWarning;
import entity.warning.TriggerWarningEntry;
import interface_adapter.timeline.WarningDetailsState;
import interface_adapter.timeline.WarningDetailsViewModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import view.CommunityWarningsView.AccuracyReviewAction;

/**
 * Swing dialog presenting expanded consolidated trigger warning details and contributing individual
 * reports with attached reviews (UC 8).
 */
public final class WarningDetailsDialog extends JDialog {
  private static final int GAP = 12;

  private final WarningDetailsViewModel viewModel;
  private final boolean signedIn;
  private final AccuracyReviewAction submitAccuracy;
  private final Runnable refreshListener = this::refresh;
  private final JLabel headerLabel = new JLabel("Trigger Warning Details");
  private final JTextArea summary = new JTextArea();
  private final JPanel reports = new JPanel();

  /**
   * Constructs the modal details dialog observing {@link WarningDetailsViewModel}.
   *
   * @param owner parent window, or {@code null}
   * @param viewModel observable warning details state
   */
  public WarningDetailsDialog(Window owner, WarningDetailsViewModel viewModel) {
    this(owner, viewModel, false, null);
  }

  /** Creates a details dialog with review controls for individual community reports. */
  public WarningDetailsDialog(
      Window owner,
      WarningDetailsViewModel viewModel,
      boolean signedIn,
      AccuracyReviewAction submitAccuracy) {
    super(owner, "Trigger Warning Details", ModalityType.APPLICATION_MODAL);
    this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
    this.signedIn = signedIn;
    this.submitAccuracy = submitAccuracy;
    setLayout(new BorderLayout(GAP, GAP));
    getRootPane().setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    add(headerLabel, BorderLayout.NORTH);
    final JPanel content = new JPanel(new BorderLayout(GAP, GAP));
    summary.setEditable(false);
    summary.setLineWrap(true);
    summary.setWrapStyleWord(true);
    summary.setOpaque(false);
    content.add(summary, BorderLayout.NORTH);
    reports.setLayout(new BoxLayout(reports, BoxLayout.Y_AXIS));
    content.add(new JScrollPane(reports), BorderLayout.CENTER);
    add(content, BorderLayout.CENTER);
    final JPanel footer = new JPanel(new BorderLayout(GAP, 0));
    footer.add(TriggerTimelinePanel.providerAttributionLabel(), BorderLayout.WEST);
    final JButton close = new JButton("Close");
    close.addActionListener(event -> dispose());
    footer.add(close, BorderLayout.EAST);
    add(footer, BorderLayout.SOUTH);
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    setPreferredSize(new java.awt.Dimension(620, 460));
    this.viewModel.addListener(refreshListener);
    addWindowListener(
        new WindowAdapter() {
          @Override
          public void windowClosed(WindowEvent event) {
            WarningDetailsDialog.this.viewModel.removeListener(refreshListener);
          }
        });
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
    if (state.isLoading()) {
      final ConsolidatedTriggerWarning pendingWarning = state.getWarning();
      headerLabel.setText(
          pendingWarning == null
              ? "Loading warning details…"
              : pendingWarning.getCategory().getDisplayName() + " · Loading reports…");
      summary.setText(
          pendingWarning == null
              ? ""
              : "Severity: "
                  + pendingWarning.getSeverity()
                  + "\nLocation: "
                  + pendingWarning.getLocation().formatLocation()
                  + "\n\n"
                  + pendingWarning.getDescription());
      reports.removeAll();
      reports.add(new JLabel("Loading submitted reports…"));
    } else if (state.getErrorMessage() != null) {
      headerLabel.setText(state.getErrorMessage());
      summary.setText("");
      reports.removeAll();
    } else if (warning != null) {
      headerLabel.setText(
          warning.getCategory().getDisplayName()
              + " ("
              + warning.getConfidenceScore()
              + "% consolidation score, "
              + entries.size()
              + " reports)");
      summary.setText(
          "Severity: "
              + warning.getSeverity()
              + "\nLocation: "
              + warning.getLocation().formatLocation()
              + "\n\n"
              + warning.getDescription());
      reports.removeAll();
      if (entries.isEmpty()) {
        reports.add(new JLabel("No contributing reports are available."));
      } else {
        final JLabel reportsHeading = new JLabel("Contributing reports");
        reportsHeading.setFont(reportsHeading.getFont().deriveFont(Font.BOLD, 15f));
        reports.add(reportsHeading);
        reports.add(Box.createVerticalStrut(GAP));
        for (TriggerWarningEntry entry : entries) {
          reports.add(reportCard(entry));
          reports.add(Box.createVerticalStrut(GAP));
        }
      }
    } else {
      headerLabel.setText("Trigger Warning Details");
      summary.setText("");
      reports.removeAll();
    }
    reports.revalidate();
    reports.repaint();
  }

  private JPanel reportCard(TriggerWarningEntry entry) {
    final JPanel card = new JPanel();
    card.setAlignmentX(Component.LEFT_ALIGNMENT);
    card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
    card.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createEtchedBorder(),
        BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP)));
    final JLabel source = new JLabel(sourceLabel(entry));
    source.setFont(source.getFont().deriveFont(Font.BOLD));
    card.add(source);
    card.add(Box.createVerticalStrut(4));
    card.add(
        new JLabel(
            entry.getCategory().getDisplayName()
                + " · "
                + entry.getSeverity()
                + " · "
                + entry.getLocation().formatLocation()));
    card.add(Box.createVerticalStrut(4));
    final JTextArea description = new JTextArea(entry.getDescription());
    description.setEditable(false);
    description.setLineWrap(true);
    description.setWrapStyleWord(true);
    description.setOpaque(false);
    card.add(description);
    card.add(Box.createVerticalStrut(4));
    card.add(new JLabel(reviewSummary(entry)));
    if (canReviewReport(entry)) {
      card.add(Box.createVerticalStrut(6));
      final javax.swing.JButton review = new javax.swing.JButton("Review this report");
      review.setName("reviewReport-" + entry.getId());
      review.addActionListener(event -> openReview(entry));
      card.add(review);
    }
    return card;
  }

  static boolean canReviewReport(TriggerWarningEntry entry) {
    return entry != null && "community".equalsIgnoreCase(entry.getSource());
  }

  private static String sourceLabel(TriggerWarningEntry entry) {
    return "doesthedogdie".equalsIgnoreCase(entry.getSource())
        ? "Does the Dog Die report"
        : "Viewer submitted report";
  }

  private void openReview(TriggerWarningEntry entry) {
    final JDialog reviewDialog =
        new JDialog(this, "Review Individual Report", ModalityType.APPLICATION_MODAL);
    final WarningDetailsView reviewForm =
        new WarningDetailsView(reviewDialog::dispose, signedIn, submitAccuracy);
    reviewForm.display(entry, OptionalInt.empty());
    reviewDialog.setContentPane(reviewForm);
    reviewDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    reviewDialog.pack();
    reviewDialog.setLocationRelativeTo(this);
    reviewDialog.setVisible(true);
  }

  private static String reviewSummary(TriggerWarningEntry entry) {
    final List<String> reviews = new ArrayList<>();
    for (var review : entry.getReviews()) {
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
    return reviews.isEmpty() ? "No attached review details." : String.join("; ", reviews);
  }
}
