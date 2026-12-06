package view;

import static view.SwingTheme.ACCENT;
import static view.SwingTheme.EDGE;
import static view.SwingTheme.INK;
import static view.SwingTheme.MUTED;
import static view.SwingTheme.PAGE;
import static view.SwingTheme.SURFACE;
import static view.SwingTheme.TINT;

import entity.TriggerWarning;
import entity.location.TimeSpanLocation;
import entity.warning.TriggerWarningEntry;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import view.CommunityWarningsView.AccuracyReview;
import view.CommunityWarningsView.AccuracyReviewAction;
import view.CommunityWarningsView.TimingReview;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.UIManager;
import view.CommunityWarningsView.AccuracyReview;
import view.CommunityWarningsView.AccuracyReviewAction;
import view.CommunityWarningsView.TimingReview;

/** Details and accuracy review for a single trigger warning. */
final class WarningDetailsView extends JPanel {
  private final JLabel category = label("", 24, Font.BOLD, INK);
  private final JLabel level = label("", 12, Font.BOLD, ACCENT);
  private final JLabel metadata = label("", 13, Font.PLAIN, MUTED);
  private final JTextArea scene = area(2, CommunityFormStyle.FIELD);
  private final JButton revealSpoiler = new JButton("Reveal spoiler");
  private JScrollPane descriptionPane;
  private TriggerWarning displayedWarning;
  private final JLabel submitted = label("", 13, Font.PLAIN, MUTED);
  private final JPanel likes = row(8);
  private final JLabel activity = label(" ", 13, Font.PLAIN, MUTED);
  private final JButton likeWarning = new JButton("Like warning");
  private final JLabel likeStatus = label(" ", 12, Font.PLAIN, MUTED);
  private Function<String, Boolean> likeAction;
  private final JButton deleteWarning = new JButton("Delete warning");
  private final JLabel deleteStatus = label("", 12, Font.PLAIN, MUTED);
  private Predicate<String> ownsWarning;
  private Predicate<String> deleteAction;
  private final JLabel confidence = label("", 13, Font.BOLD, ACCENT);
  private final ButtonGroup startTime = new ButtonGroup();
  private final ButtonGroup endTime = new ButtonGroup();
  private final ButtonGroup description = new ButtonGroup();
  private final ButtonGroup severity = new ButtonGroup();
  private final JPanel timing = new JPanel(new GridLayout(0, 1, 0, 6));
  private final JScrollPane page = new JScrollPane();
  private final JButton submitReview = new JButton("Submit review");
  private String warningId;
  private final JLabel reviewStatus = label(" ", 12, Font.PLAIN, MUTED);
  private Function<String, OptionalInt> confidenceScore;

  WarningDetailsView(Runnable back, boolean signedIn, AccuracyReviewAction submitAccuracy) {
    super(new BorderLayout(0, 10));
    setBackground(PAGE);
    setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

    JPanel header = stack();
    JButton previous = CommunityFormStyle.action(new JButton("Back to warning"), false);
    previous.addActionListener(event -> back.run());
    append(header, previous, 10);
    append(header, label("Trigger warning details", 28, Font.BOLD, INK), 0);
    add(header, BorderLayout.NORTH);

    JPanel content = stack();
    append(content, summary(), 12);
    append(content, accuracyForm(signedIn, submitAccuracy), 0);
    content.add(Box.createVerticalGlue());
    page.setViewportView(content);
    page.setBorder(BorderFactory.createEmptyBorder());
    page.setPreferredSize(new Dimension(540, 380));
    page.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    page.getVerticalScrollBar().setUnitIncrement(16);
    add(page, BorderLayout.CENTER);
  }

  private JPanel summary() {
    final JPanel summary = card();
    JPanel headline = row(10);
    for (JLabel value : List.of(category, metadata)) {
      int height = value.getFontMetrics(value.getFont()).getHeight();
      value.setPreferredSize(new Dimension(0, height));
      value.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }
    headline.add(category, BorderLayout.CENTER);
    level.setOpaque(true);
    level.setBackground(TINT);
    level.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
    headline.add(level, BorderLayout.EAST);
    append(summary, compact(headline), 6);
    append(summary, metadata, 4);
    append(summary, submitted, 12);
    scene.setEditable(false);
    descriptionPane = new JScrollPane(scene);
    descriptionPane.setBorder(BorderFactory.createEmptyBorder());
    descriptionPane.setMaximumSize(
        new Dimension(Integer.MAX_VALUE, scene.getPreferredSize().height + 14));
    CommunityFormStyle.action(revealSpoiler, false);
    revealSpoiler.addActionListener(event -> showDescription());
    append(summary, revealSpoiler, 10);
    append(summary, descriptionPane, 12);

    JPanel authorActivity = row(0);
    authorActivity.add(activity, BorderLayout.CENTER);
    authorActivity.add(likeStatus, BorderLayout.SOUTH);
    likes.add(authorActivity, BorderLayout.CENTER);
    CommunityFormStyle.action(likeWarning, false);
    likes.add(likeWarning, BorderLayout.EAST);
    likeWarning.addActionListener(event -> submitLike());
    append(summary, compact(likes), 6);
    CommunityFormStyle.action(deleteWarning, false);
    deleteWarning.setForeground(new Color(0x922C34));
    deleteWarning.setVisible(false);
    deleteStatus.setVisible(false);
    deleteWarning.addActionListener(
        event ->
            confirmDelete(
                () ->
                    JOptionPane.showConfirmDialog(
                            this,
                            "Delete this warning and its reviews, likes, and comments?",
                            "Delete warning",
                            JOptionPane.OK_CANCEL_OPTION,
                            JOptionPane.WARNING_MESSAGE)
                        == JOptionPane.OK_OPTION));
    append(summary, deleteWarning, 4);
    append(summary, deleteStatus, 4);
    append(summary, confidence, 0);
    return summary;
  }

  private JPanel accuracyForm(boolean signedIn, AccuracyReviewAction submitAccuracy) {
    JPanel form = card();
    append(form, label("Review this warning", 20, Font.BOLD, INK), 10);

    timing.setOpaque(false);
    timing.add(
        choices(
            "Start time", true, startTime, TimingReview.values(), "Good", "Too early", "Too late"));
    timing.add(
        choices(
            "End time", false, endTime, TimingReview.values(), "Good", "Too early", "Too late"));
    append(form, compact(timing), 6);
    append(
        form,
        choices(
            "Description", true, description, AccuracyReview.values(), "Accurate", "Inaccurate"),
        6);
    append(
        form,
        choices("Severity", false, severity, AccuracyReview.values(), "Accurate", "Inaccurate"),
        6);

    JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    actions.setOpaque(false);
    JButton cancel = CommunityFormStyle.action(new JButton("Cancel review"), false);
    applySubmitStyle();
    submitReview.addPropertyChangeListener("enabled", event -> applySubmitStyle());
    cancel.addActionListener(event -> resetReview());
    actions.add(submitReview);
    actions.add(cancel);

    if (!signedIn) {
      actions.add(label("Sign in to submit a review.", 12, Font.PLAIN, MUTED));
    } else if (submitAccuracy == null) {
      actions.add(label("Review submission is unavailable.", 12, Font.PLAIN, MUTED));
    } else {
      submitReview.addActionListener(
          event -> {
            try {
              submitAccuracy.submit(
                  warningId,
                  selection(startTime, TimingReview.class),
                  selection(endTime, TimingReview.class),
                  selection(description, AccuracyReview.class),
                  selection(severity, AccuracyReview.class));
            } catch (IllegalArgumentException error) {
              reviewStatus.setText(error.getMessage());
              return;
            } catch (RuntimeException error) {
              reviewStatus.setText("Could not save your review. Please try again.");
              return;
            }
            AccuracyReview submittedSeverity = selection(severity, AccuracyReview.class);
            resetReview();
            reviewStatus.setText(
                submittedSeverity == null
                    ? "Review submitted."
                    : "Review submitted. Severity: "
                        + (submittedSeverity == AccuracyReview.ACCURATE
                            ? "Accurate"
                            : "Inaccurate"));
            refreshConfidence();
          });
      for (ButtonGroup group : List.of(startTime, endTime, description, severity)) {
        group
            .getElements()
            .asIterator()
            .forEachRemaining(
                button -> button.addActionListener(event -> submitReview.setEnabled(true)));
      }
    }
    JSeparator divider = new JSeparator();
    divider.setForeground(EDGE);
    divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
    append(form, divider, 10);
    append(form, compact(actions), 4);
    append(form, reviewStatus, 0);
    resetReview();
    return form;
  }

  private void applySubmitStyle() {
    CommunityFormStyle.action(submitReview, submitReview.isEnabled());
    if (!submitReview.isEnabled()) {
      submitReview.setForeground(MUTED);
    }
  }

  private static JPanel choices(
      String title, boolean shaded, ButtonGroup group, Enum<?>[] values, String... labels) {
    JPanel row = new JPanel(new GridBagLayout());
    row.setBackground(shaded ? CommunityFormStyle.FIELD : SURFACE);
    row.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
    GridBagConstraints cell = new GridBagConstraints();
    cell.anchor = GridBagConstraints.LINE_START;
    cell.fill = GridBagConstraints.HORIZONTAL;
    cell.weightx = 1;
    cell.gridx = 0;
    JLabel field = label(title, 14, Font.BOLD, INK);
    field.setPreferredSize(new Dimension(100, field.getPreferredSize().height));
    row.add(field, cell);
    for (int i = 0; i < 3; i++) {
      cell.gridx++;
      if (i >= labels.length) {
        row.add(Box.createHorizontalStrut(88), cell);
        continue;
      }
      JRadioButton option = new JRadioButton(labels[i]);
      option.setActionCommand(values[i].name());
      option.getAccessibleContext().setAccessibleName(title + ": " + labels[i]);
      option.setOpaque(false);
      option.setForeground(INK);
      option.setMinimumSize(option.getPreferredSize());
      option.setPreferredSize(new Dimension(88, option.getPreferredSize().height));
      group.add(option);
      row.add(option, cell);
    }
    return compact(row);
  }

  private static JPanel compact(JPanel panel) {
    panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
    return panel;
  }

  private static <E extends Enum<E>> E selection(ButtonGroup group, Class<E> type) {
    ButtonModel selected = group.getSelection();
    return selected == null ? null : Enum.valueOf(type, selected.getActionCommand());
  }

  /** Shows the review form for a contributing user-submitted report. */
  void display(TriggerWarningEntry warning, OptionalInt score) {
    warningId = warning.getId();
    deleteStatus.setVisible(false);
    deleteWarning.setVisible(false);
    likeWarning.setVisible(false);
    likes.setVisible(false);
    submitted.setVisible(false);
    timing.setVisible(warning.getLocation() instanceof TimeSpanLocation);
    category.setText(warning.getCategory().getDisplayName());
    category.setToolTipText(category.getText());
    level.setText(warning.getSeverity().name());
    switch (warning.getSeverity()) {
      case HIGH:
        level.setBackground(new Color(0xFCE8E8));
        level.setForeground(new Color(0x922C34));
        break;
      case MEDIUM:
        level.setBackground(new Color(0xFFF2D9));
        level.setForeground(new Color(0x81560E));
        break;
      default:
        level.setBackground(TINT);
        level.setForeground(ACCENT);
        break;
    }
    final String source =
        "doesthedogdie".equalsIgnoreCase(warning.getSource())
            ? "Does the Dog Die"
            : "A viewer";
    metadata.setText(warning.getLocation().formatLocation() + "   ·   " + source);
    metadata.setToolTipText(metadata.getText());
    confidenceScore = ignored -> score;
    refreshConfidence();
    displayedWarning = null;
    revealSpoiler.setVisible(false);
    descriptionPane.setVisible(true);
    scene.setText(warning.getDescription());
    scene.setCaretPosition(0);
    resetReview();
    page.getViewport().setViewPosition(new Point());
  }

  private void resetReview() {
    reviewStatus.setText(" ");
    startTime.clearSelection();
    endTime.clearSelection();
    description.clearSelection();
    severity.clearSelection();
    submitReview.setEnabled(false);
  }

  void display(TriggerWarning warning, String range, Function<String, OptionalInt> score) {
    warningId = warning.getId();
    deleteStatus.setVisible(false);
    deleteWarning.setVisible(canDelete(warningId));
    timing.setVisible(warning.getStartSeconds() != null);
    category.setText(warning.getCategory().getDisplayName());
    category.setToolTipText(category.getText());
    level.setText(warning.getSeverity().name());
    switch (warning.getSeverity()) {
      case HIGH:
        level.setBackground(new Color(0xFCE8E8));
        level.setForeground(new Color(0x922C34));
        break;
      case MEDIUM:
        level.setBackground(new Color(0xFFF2D9));
        level.setForeground(new Color(0x81560E));
        break;
      default:
        level.setBackground(TINT);
        level.setForeground(ACCENT);
        break;
    }
    metadata.setText(range + "   ·   Reported by " + warning.getAuthorName());
    metadata.setToolTipText(metadata.getText());
    likeStatus.setText(" ");
    likeWarning.setVisible(likeAction != null);
    likeWarning.setEnabled(true);
    updateActivity(warning, warning.getLikesReceived());
    likes.setVisible(likeAction != null || activity.isVisible());
    compact(likes);
    submitted.setVisible(warning.getCreatedAt() != null);
    if (warning.getCreatedAt() != null) {
      submitted.setText(
          "Submitted "
              + warning
                  .getCreatedAt()
                  .atZone(java.time.ZoneId.systemDefault())
                  .format(
                      java.time.format.DateTimeFormatter.ofPattern(
                          "MMM d, uuuu", java.util.Locale.ENGLISH)));
    }
    confidenceScore = score;
    refreshConfidence();
    // Each visit starts with the spoiler hidden, including revisits to the same report.
    displayedWarning = warning;
    if (warning.containsSpoilers()) {
      // Clear the Swing text component itself so hidden text cannot be selected.
      scene.setText("");
      descriptionPane.setVisible(false);
      revealSpoiler.setVisible(true);
    } else {
      showDescription();
    }
    resetReview();
    page.getViewport().setViewPosition(new Point());
  }

  void setDeleteActions(Predicate<String> ownsWarning, Predicate<String> deleteAction) {
    this.ownsWarning = ownsWarning;
    this.deleteAction = deleteAction;
  }

  private boolean canDelete(String id) {
    try {
      return ownsWarning != null && ownsWarning.test(id);
    } catch (RuntimeException error) {
      return false;
    }
  }

  void confirmDelete(java.util.function.BooleanSupplier confirmed) {
    if (!deleteWarning.isVisible() || !confirmed.getAsBoolean()) {
      return;
    }
    try {
      if (deleteAction.test(warningId)) {
        deleteWarning.setVisible(false);
        return;
      }
      deleteStatus.setText("This warning is no longer available to delete.");
    } catch (RuntimeException error) {
      deleteStatus.setText("Could not delete the warning. Please try again.");
    }
    deleteStatus.setVisible(true);
  }

  void setLikeAction(Function<String, Boolean> likeAction) {
    this.likeAction = likeAction;
  }

  private void submitLike() {
    try {
      boolean added = likeAction.apply(warningId);
      Integer total = displayedWarning.getLikesReceived();
      if (added && total != null) {
        updateActivity(displayedWarning, total + 1);
      }
      likeStatus.setText(added ? "Liked." : "You already liked this warning.");
      likeWarning.setEnabled(false);
    } catch (RuntimeException error) {
      likeStatus.setText("Could not save your like. Please try again.");
    }
  }

  private void updateActivity(TriggerWarning warning, Integer likes) {
    boolean showActivity = warning.getMoviesReviewed() != null && likes != null;
    activity.setText(
        showActivity
            ? "Movies reviewed: " + warning.getMoviesReviewed() + "   ·   Likes received: " + likes
            : "");
    activity.setVisible(showActivity);
  }

  private void refreshConfidence() {
    confidence.setVisible(confidenceScore != null);
    if (confidenceScore == null) {
      confidence.setText("");
      return;
    }
    OptionalInt result;
    try {
      result = confidenceScore.apply(warningId);
    } catch (RuntimeException error) {
      result = OptionalInt.empty();
    }
    confidence.setText(
        "Community confidence score: "
            + (result.isPresent() ? result.getAsInt() + "%" : "Unavailable"));
  }

  private void showDescription() {
    scene.setText(displayedWarning.getDescription());
    scene.setCaretPosition(0);
    revealSpoiler.setVisible(false);
    descriptionPane.setVisible(true);
  }

  private static JPanel stack() {
    JPanel panel = new JPanel();
    panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
    panel.setBackground(PAGE);
    return panel;
  }

  private static void append(JPanel stack, JComponent child, int gap) {
    child.setAlignmentX(Component.LEFT_ALIGNMENT);
    stack.add(child);
    if (gap > 0) {
      stack.add(Box.createVerticalStrut(gap));
    }
  }

  private static JPanel card() {
    JPanel panel =
        new JPanel() {
          @Override
          public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
          }
        };
    panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
    panel.setBackground(SURFACE);
    panel.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(EDGE, 1, true),
            BorderFactory.createEmptyBorder(18, 20, 18, 20)));
    return panel;
  }

  private static JPanel row(int gap) {
    JPanel panel = new JPanel(new BorderLayout(gap, 0));
    panel.setOpaque(false);
    return panel;
  }

  private static JLabel label(String text, int size, int style, Color color) {
    JLabel label = new JLabel(text);
    label.putClientProperty("html.disable", Boolean.TRUE);
    label.setForeground(color);
    label.setFont(label.getFont().deriveFont(style, (float) size));
    return label;
  }

  private static JTextArea area(int rows, Color background) {
    JTextArea area = new JTextArea(rows, 40);
    area.setForeground(INK);
    area.setCaretColor(INK);
    area.setBackground(background);
    area.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 13f));
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    area.setMargin(new Insets(7, 9, 7, 9));
    return area;
  }
}
