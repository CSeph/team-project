package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import entity.WarningComment;
import use_case.comment_on_warning.CommentOnWarningInputBoundary;
import use_case.comment_on_warning.CommentOnWarningInputData;
import use_case.comment_on_warning.CommentOnWarningOutputBoundary;
import use_case.community.CommunityWarningQueries;
import use_case.create_category.CreateCategoryInputBoundary;
import use_case.create_category.CreateCategoryInputData;
import use_case.create_category.CreateCategoryOutputBoundary;
import use_case.submit_warning.SubmitWarningInputBoundary;
import use_case.submit_warning.SubmitWarningInputData;
import use_case.submit_warning.SubmitWarningOutputBoundary;
import use_case.submit_warning.SubmitWarningOutputData;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.function.Function;

/** Movie-specific community warning and review forms. */
public final class CommunityWarningsView extends JPanel implements SubmitWarningOutputBoundary,
        CreateCategoryOutputBoundary, CommentOnWarningOutputBoundary {
    private static final String REVIEW = "Review";
    private static final String WARNING = "Warning";
    private static final String CATEGORY = "Category";
    private static final String COMMENT = "Comment";

    private final String movieId;
    private final String authorId;
    private final CommunityWarningQueries queries;
    private final Function<String, OptionalInt> confidenceScore;
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final JLabel status = new JLabel(" ");

    private final JList<TriggerWarning> warnings = new JList<>();
    private final JTextArea review = textArea(8);
    private final JButton openReview = button("View warning details", () -> {
        TriggerWarning selected = warnings.getSelectedValue();
        if (selected != null) {
            openReviewForm(selected.getId());
        }
    });

    private final JComboBox<TriggerCategory> categories = new JComboBox<>();
    private final JComboBox<SeverityThreshold> severity = new JComboBox<>(SeverityThreshold.values());
    private final JTextField startTime = new JTextField(8);
    private final JTextField endTime = new JTextField(8);
    private final JTextArea description = textArea(3);
    private final JTextField categoryName = new JTextField(24);
    private final JTextArea categoryDescription = textArea(3);
    private final CommentReviewView commentReview;

    private SubmitWarningInputBoundary submitWarning;
    private CreateCategoryInputBoundary createCategory;
    private CommentOnWarningInputBoundary commentOnWarning;

    public enum TimingReview {
        GOOD, TOO_EARLY, TOO_LATE
    }

    public enum AccuracyReview {
        ACCURATE, INACCURATE
    }

    @FunctionalInterface
    public interface AccuracyReviewAction {
        /** Each unanswered field is null. */
        void submit(String warningId, TimingReview startTime, TimingReview endTime,
                    AccuracyReview description, AccuracyReview severity);
    }

    public CommunityWarningsView(String movieId, String authorId, CommunityWarningQueries queries) {
        this(movieId, authorId, queries, warningId -> OptionalInt.empty(), null);
    }

    /** Accepts a community confidence percentage and a review action when available. */
    public CommunityWarningsView(String movieId, String authorId, CommunityWarningQueries queries,
                                 Function<String, OptionalInt> confidenceScore, AccuracyReviewAction submitAccuracy) {
        super(new BorderLayout(0, 8));
        this.movieId = movieId;
        this.authorId = authorId;
        this.queries = queries;
        this.confidenceScore = confidenceScore;

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        severity.setSelectedItem(null);
        cards.add(reviewForm(), REVIEW);
        cards.add(warningForm(), WARNING);
        cards.add(categoryForm(), CATEGORY);
        commentReview = new CommentReviewView(text -> {
            TriggerWarning selected = warnings.getSelectedValue();
            commentOnWarning.execute(new CommentOnWarningInputData(selected.getId(), authorId, text));
        }, () -> showCard(REVIEW), submitAccuracy);
        cards.add(commentReview, COMMENT);
        add(cards, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        refreshCategories(null);
        refreshWarnings(null);
    }

    public void setActions(SubmitWarningInputBoundary submitWarning, CreateCategoryInputBoundary createCategory,
                           CommentOnWarningInputBoundary commentOnWarning) {
        this.submitWarning = submitWarning;
        this.createCategory = createCategory;
        this.commentOnWarning = commentOnWarning;
    }

    /** Opens the review form for a warning on this movie, using its stable ID. */
    public void openReviewForm(String warningId) {
        refreshWarnings(warningId);
        TriggerWarning selected = warnings.getSelectedValue();
        if (selected == null || !selected.getId().equals(warningId)) {
            warnings.clearSelection();
            showCard(REVIEW);
            prepareFailView("This trigger warning is unavailable for this movie.");
            return;
        }
        commentReview.display(selected, timeRange(selected), queries.findCommentsByWarningId(warningId),
                confidenceScore.apply(warningId));
        showCard(COMMENT);
    }

    private JPanel reviewForm() {
        JPanel panel = form();
        warnings.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                if (value instanceof TriggerWarning) {
                    TriggerWarning warning = (TriggerWarning) value;
                    value = warning.getCategory().getDisplayName() + " · " + timeRange(warning)
                            + " · " + warning.getSeverity() + " · " + warning.getAuthorId();
                }
                putClientProperty("html.disable", Boolean.TRUE);
                return super.getListCellRendererComponent(list, value, index, selected, focus);
            }
        });
        warnings.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        warnings.setVisibleRowCount(5);
        warnings.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedWarning();
            }
        });
        review.setEditable(false);
        field(panel, "Submitted warnings", new JScrollPane(warnings));
        JScrollPane reviews = new JScrollPane(review);
        reviews.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(reviews);
        panel.add(actions(button("Add warning", () -> showCard(WARNING)), openReview));
        return panel;
    }

    private JPanel warningForm() {
        JPanel panel = form();
        DefaultListCellRenderer categoryLabel = new DefaultListCellRenderer();
        categoryLabel.putClientProperty("html.disable", Boolean.TRUE);
        categories.setRenderer(categoryLabel);
        field(panel, "Category", categories);
        panel.add(actions(button("New category", () -> showCard(CATEGORY))));
        field(panel, "Severity", severity);
        field(panel, "Start time (HH:mm:ss, optional)", startTime);
        field(panel, "End time (HH:mm:ss, optional)", endTime);
        field(panel, "Warning description", new JScrollPane(description));
        panel.add(actions(button("Submit warning", this::submitWarning),
                button("Cancel", () -> {
                    clearWarning();
                    showCard(REVIEW);
                })));
        return panel;
    }

    private JPanel categoryForm() {
        JPanel panel = form();
        field(panel, "Category name", categoryName);
        field(panel, "Category description", new JScrollPane(categoryDescription));
        panel.add(actions(button("Create category", () -> createCategory.execute(
                new CreateCategoryInputData(categoryName.getText(), categoryDescription.getText()))),
                button("Cancel", () -> {
                    clearCategory();
                    showCard(WARNING);
                })));
        return panel;
    }

    private void submitWarning() {
        String startText = startTime.getText().strip();
        String endText = endTime.getText().strip();
        Integer start = null;
        Integer end = null;
        if (!startText.isEmpty() || !endText.isEmpty()) {
            try {
                start = parseTime(startText);
                end = parseTime(endText);
            }
            catch (IllegalArgumentException | ArithmeticException exception) {
                prepareFailView("Enter both times as HH:mm:ss, or leave both empty.");
                return;
            }
        }
        TriggerCategory selected = (TriggerCategory) categories.getSelectedItem();
        submitWarning.execute(new SubmitWarningInputData(movieId, authorId,
                selected == null ? null : selected.getName(), start, end, description.getText(),
                (SeverityThreshold) severity.getSelectedItem()));
    }

    @Override
    public void prepareSuccessView(SubmitWarningOutputData result) {
        clearWarning();
        refreshWarnings(result.getWarningId());
        showCard(REVIEW);
        status.setText(result.getConfirmation());
    }

    @Override
    public void prepareSuccessView(String category) {
        clearCategory();
        refreshCategories(category);
        showCard(WARNING);
        status.setText("Category created.");
    }

    @Override
    public void prepareSuccessView(WarningComment saved) {
        showSelectedWarning();
        commentReview.displayComments(queries.findCommentsByWarningId(saved.getWarningId()));
        status.setText("Comment posted.");
    }

    @Override
    public void prepareFailView(String message) {
        status.setText(message);
    }

    private void refreshCategories(String selectedName) {
        List<TriggerCategory> items = queries.listCategories();
        categories.setModel(new DefaultComboBoxModel<>(items.toArray(new TriggerCategory[0])));
        categories.setSelectedItem(items.stream().filter(item -> item.getName().equals(selectedName))
                .findFirst().orElse(null));
    }

    private void refreshWarnings(String selectedId) {
        List<TriggerWarning> items = queries.findWarningsByMediaId(movieId);
        warnings.setListData(items.toArray(new TriggerWarning[0]));
        if (selectedId == null && !items.isEmpty()) {
            warnings.setSelectedIndex(0);
        } else {
            items.stream().filter(item -> item.getId().equals(selectedId)).findFirst()
                    .ifPresent(warning -> warnings.setSelectedValue(warning, true));
        }
        showSelectedWarning();
    }

    private void showSelectedWarning() {
        TriggerWarning warning = warnings.getSelectedValue();
        openReview.setEnabled(warning != null);
        if (warning == null) {
            review.setText(warnings.getModel().getSize() == 0 ? "This movie has no community warnings yet."
                    : "Select a trigger warning to view its details.");
            return;
        }
        StringBuilder text = new StringBuilder(warning.getSeverity().name())
                .append(" · ").append(warning.getDescription()).append("\n\nComments\n");
        List<WarningComment> comments = queries.findCommentsByWarningId(warning.getId());
        if (comments.isEmpty()) {
            text.append("No comments yet.");
        }
        for (WarningComment item : comments) {
            text.append(item.getAuthorId()).append(" — ").append(item.getText()).append("\n");
        }
        review.setText(text.toString());
        review.setCaretPosition(0);
    }

    private static String timeRange(TriggerWarning warning) {
        if (warning.getStartSeconds() == null) {
            return "Entire movie";
        }
        return formatTime(warning.getStartSeconds()) + " – " + formatTime(warning.getEndSeconds());
    }

    private static String formatTime(int seconds) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static int parseTime(String text) {
        if (!text.matches("[0-9]{2,}:[0-5][0-9]:[0-5][0-9]")) {
            throw new IllegalArgumentException("Expected HH:mm:ss");
        }
        String[] parts = text.split(":");
        int hoursInSeconds = Math.multiplyExact(Integer.parseInt(parts[0]), 3600);
        int remainingSeconds = Integer.parseInt(parts[1]) * 60 + Integer.parseInt(parts[2]);
        return Math.addExact(hoursInSeconds, remainingSeconds);
    }

    private void showCard(String name) {
        status.setText(" ");
        layout.show(cards, name);
    }

    private void clearWarning() {
        categories.setSelectedItem(null);
        severity.setSelectedItem(null);
        startTime.setText("");
        endTime.setText("");
        description.setText("");
    }

    private void clearCategory() {
        categoryName.setText("");
        categoryDescription.setText("");
    }

    private static JPanel form() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.PAGE_AXIS));
        return form;
    }

    private static void field(JPanel form, String name, JComponent input) {
        JLabel label = new JLabel(name);
        label.setLabelFor(input instanceof JScrollPane ? ((JScrollPane) input).getViewport().getView() : input);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (input instanceof JTextField || input instanceof JComboBox) {
            input.setMaximumSize(new Dimension(Integer.MAX_VALUE, input.getPreferredSize().height));
        }
        form.add(label);
        form.add(input);
    }

    private static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(rows, 36);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private static JButton button(String name, Runnable action) {
        JButton button = new JButton(name);
        button.addActionListener(event -> action.run());
        return button;
    }

    private static JPanel actions(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 2));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (JButton button : buttons) {
            row.add(button);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
