package view;

import entity.TriggerWarning;
import entity.WarningComment;
import view.CommunityWarningsView.AccuracyReview;
import view.CommunityWarningsView.AccuracyReviewAction;
import view.CommunityWarningsView.TimingReview;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;

/** Details, accuracy review and comments for a single trigger warning. */
final class CommentReviewView extends JPanel {
    private static final Color PAGE = new Color(0xF0F4F8);
    private static final Color SURFACE = Color.WHITE;
    private static final Color INK = new Color(0x15263C);
    private static final Color MUTED = new Color(0x495C71);
    private static final Color EDGE = new Color(0xD8E2ED);
    private static final Color ACCENT = new Color(0x214DA0);

    private final JLabel category = label("", 20, Font.BOLD, INK);
    private final JLabel level = label("", 12, Font.BOLD, ACCENT);
    private final JLabel metadata = label("", 13, Font.PLAIN, MUTED);
    private final JTextArea scene = area(2, SURFACE);
    private final JTextArea thread = area(5, PAGE);
    private final JTextArea draft = area(2, SURFACE);
    private final JLabel count = label("", 12, Font.BOLD, MUTED);
    private final JLabel confidence = label("", 13, Font.BOLD, ACCENT);
    private final ButtonGroup startTime = new ButtonGroup();
    private final ButtonGroup endTime = new ButtonGroup();
    private final ButtonGroup description = new ButtonGroup();
    private final ButtonGroup severity = new ButtonGroup();
    private final JPanel timing = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JScrollPane page = new JScrollPane();
    private final JButton submitReview = new JButton("Submit review");
    private String warningId;

    CommentReviewView(Consumer<String> post, Runnable back, AccuracyReviewAction submitAccuracy) {
        super(new BorderLayout(0, 10));
        setBackground(PAGE);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel header = row(10);
        header.add(label("Trigger warning details", 23, Font.BOLD, INK), BorderLayout.CENTER);
        JButton previous = new JButton("Back to warning");
        previous.addActionListener(event -> back.run());
        header.add(previous, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel content = stack();
        append(content, summary(), 12);
        append(content, accuracyForm(submitAccuracy), 12);
        append(content, commentsPanel(post), 0);
        page.setViewportView(content);
        page.setBorder(BorderFactory.createEmptyBorder());
        page.setPreferredSize(new Dimension(540, 640));
        page.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        page.getVerticalScrollBar().setUnitIncrement(16);
        add(page, BorderLayout.CENTER);
    }

    private JPanel summary() {
        JPanel summary = card();
        JPanel headline = row(10);
        for (JLabel value : List.of(category, metadata)) {
            int height = value.getFontMetrics(value.getFont()).getHeight();
            value.setPreferredSize(new Dimension(0, height));
            value.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }
        headline.add(category, BorderLayout.CENTER);
        level.setOpaque(true);
        level.setBackground(new Color(0xE7EFFD));
        level.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
        headline.add(level, BorderLayout.EAST);
        append(summary, headline, 6);
        append(summary, metadata, 6);
        scene.setEditable(false);
        scene.setMargin(new Insets(2, 0, 2, 0));
        JScrollPane descriptionPane = new JScrollPane(scene);
        descriptionPane.setBorder(BorderFactory.createEmptyBorder());
        append(summary, descriptionPane, 6);
        append(summary, confidence, 0);
        return summary;
    }

    private JPanel commentsPanel(Consumer<String> post) {
        JPanel comments = card();
        JPanel heading = row(8);
        heading.add(label("Community comments", 16, Font.BOLD, INK), BorderLayout.CENTER);
        count.setLabelFor(thread);
        heading.add(count, BorderLayout.EAST);
        append(comments, heading, 6);

        thread.setEditable(false);
        JScrollPane discussion = new JScrollPane(thread);
        discussion.setBorder(BorderFactory.createLineBorder(EDGE));
        append(comments, discussion, 6);

        JLabel prompt = label("Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)",
                12, Font.PLAIN, MUTED);
        prompt.setLabelFor(draft);
        append(comments, prompt, 6);
        JScrollPane editor = new JScrollPane(draft);
        editor.setBorder(BorderFactory.createLineBorder(EDGE));
        append(comments, editor, 6);

        JPanel actions = row(0);
        JButton submit = new JButton("Post comment");
        submit.addActionListener(event -> post.accept(draft.getText()));
        actions.add(submit, BorderLayout.EAST);
        append(comments, actions, 0);
        return comments;
    }

    private JPanel accuracyForm(AccuracyReviewAction submitAccuracy) {
        JPanel form = card();
        append(form, label("Review this warning", 16, Font.BOLD, INK), 6);

        timing.setOpaque(false);
        timing.add(choices("Start time", startTime, TimingReview.values(), "Good", "Too early", "Too late"));
        timing.add(choices("End time", endTime, TimingReview.values(), "Good", "Too early", "Too late"));
        append(form, timing, 6);
        append(form, choices("Description", description, AccuracyReview.values(), "Accurate", "Inaccurate"), 6);
        append(form, choices("Severity", severity, AccuracyReview.values(), "Accurate", "Inaccurate"), 6);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Cancel review");
        cancel.addActionListener(event -> resetReview());
        actions.add(submitReview);
        actions.add(cancel);
        if (submitAccuracy == null) {
            actions.add(label("Review submission is unavailable.", 12, Font.PLAIN, MUTED));
        } else {
            submitReview.addActionListener(event -> submitAccuracy.submit(warningId,
                    selection(startTime, TimingReview.class), selection(endTime, TimingReview.class),
                    selection(description, AccuracyReview.class), selection(severity, AccuracyReview.class)));
            for (ButtonGroup group : List.of(startTime, endTime, description, severity)) {
                group.getElements().asIterator().forEachRemaining(button ->
                        button.addActionListener(event -> submitReview.setEnabled(true)));
            }
        }
        append(form, actions, 0);
        resetReview();
        return form;
    }

    private static JPanel choices(String title, ButtonGroup group, Enum<?>[] values, String... labels) {
        JPanel row = row(8);
        JLabel field = label(title, 13, Font.BOLD, INK);
        field.setPreferredSize(new Dimension(104, field.getPreferredSize().height));
        row.add(field, BorderLayout.WEST);
        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        options.setOpaque(false);
        row.add(options, BorderLayout.CENTER);
        for (int i = 0; i < values.length; i++) {
            JRadioButton option = new JRadioButton(labels[i]);
            option.setActionCommand(values[i].name());
            option.getAccessibleContext().setAccessibleName(title + ": " + labels[i]);
            option.setOpaque(false);
            option.setForeground(INK);
            group.add(option);
            options.add(option);
        }
        return row;
    }

    private static <E extends Enum<E>> E selection(ButtonGroup group, Class<E> type) {
        ButtonModel selected = group.getSelection();
        return selected == null ? null : Enum.valueOf(type, selected.getActionCommand());
    }

    private void resetReview() {
        startTime.clearSelection();
        endTime.clearSelection();
        description.clearSelection();
        severity.clearSelection();
        submitReview.setEnabled(false);
    }

    void display(TriggerWarning warning, String range, List<WarningComment> comments, OptionalInt score) {
        warningId = warning.getId();
        timing.setVisible(warning.getStartSeconds() != null);
        category.setText(warning.getCategory().getDisplayName());
        category.setToolTipText(category.getText());
        level.setText(warning.getSeverity() + " severity");
        metadata.setText(range + "   ·   Reported by " + warning.getAuthorId());
        metadata.setToolTipText(metadata.getText());
        confidence.setText("Community confidence score: "
                + (score.isPresent() ? score.getAsInt() + "%" : "Unavailable"));
        scene.setText(warning.getDescription());
        scene.setCaretPosition(0);
        resetReview();
        displayComments(comments);
        page.getViewport().setViewPosition(new Point());
    }

    void displayComments(List<WarningComment> comments) {
        count.setText(comments.size() == 1 ? "1 comment" : comments.size() + " comments");
        StringBuilder entries = new StringBuilder();
        for (WarningComment item : comments) {
            if (entries.length() > 0) {
                entries.append("\n\n");
            }
            entries.append(item.getAuthorId()).append("\n").append(item.getText());
        }
        thread.setText(comments.isEmpty() ? "No comments yet." : entries.toString());
        thread.setCaretPosition(0);
        draft.setText("");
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
        JPanel panel = stack();
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE, 1, true),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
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
