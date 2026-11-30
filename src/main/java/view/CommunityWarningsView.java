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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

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
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final JLabel status = new JLabel(" ");

    private final JComboBox<TriggerWarning> warnings = new JComboBox<>();
    private final JTextArea review = textArea(8);
    private final JButton addComment = button("Add comment", () -> showCard(COMMENT));

    private final JComboBox<TriggerCategory> categories = new JComboBox<>();
    private final JComboBox<SeverityThreshold> severity = new JComboBox<>(SeverityThreshold.values());
    private final JTextField startSeconds = new JTextField(6);
    private final JTextField endSeconds = new JTextField(6);
    private final JTextArea description = textArea(3);
    private final JTextField categoryName = new JTextField(24);
    private final JTextArea categoryDescription = textArea(3);
    private final JLabel commentTarget = new JLabel();
    private final JTextArea comment = textArea(4);

    private SubmitWarningInputBoundary submitWarning;
    private CreateCategoryInputBoundary createCategory;
    private CommentOnWarningInputBoundary commentOnWarning;

    public CommunityWarningsView(String movieId, String authorId, CommunityWarningQueries queries) {
        super(new BorderLayout(0, 8));
        this.movieId = movieId;
        this.authorId = authorId;
        this.queries = queries;

        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        severity.setSelectedItem(null);
        cards.add(reviewForm(), REVIEW);
        cards.add(warningForm(), WARNING);
        cards.add(categoryForm(), CATEGORY);
        cards.add(commentForm(), COMMENT);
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

    private JPanel reviewForm() {
        JPanel panel = form();
        warnings.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                if (value instanceof TriggerWarning) {
                    TriggerWarning warning = (TriggerWarning) value;
                    value = timeRange(warning) + " · "
                            + warning.getCategory().getDisplayName() + " · " + warning.getAuthorId();
                }
                return super.getListCellRendererComponent(list, value, index, selected, focus);
            }
        });
        warnings.addActionListener(event -> showSelectedWarning());
        review.setEditable(false);
        field(panel, "Trigger warning", warnings);
        JScrollPane reviews = new JScrollPane(review);
        reviews.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(reviews);
        panel.add(actions(button("Add warning", () -> showCard(WARNING)), addComment));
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
        field(panel, "Start time in seconds (optional)", startSeconds);
        field(panel, "End time in seconds (optional)", endSeconds);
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

    private JPanel commentForm() {
        JPanel panel = form();
        panel.add(commentTarget);
        field(panel, "Comment (" + WarningComment.MAX_TEXT_LENGTH + " characters maximum)", new JScrollPane(comment));
        panel.add(actions(button("Post comment", () -> {
            TriggerWarning selected = (TriggerWarning) warnings.getSelectedItem();
            commentOnWarning.execute(new CommentOnWarningInputData(
                    selected.getId(), authorId, comment.getText()));
        }), button("Cancel", () -> {
            comment.setText("");
            showCard(REVIEW);
        })));
        return panel;
    }

    private void submitWarning() {
        String startText = startSeconds.getText().strip();
        String endText = endSeconds.getText().strip();
        Integer start = null;
        Integer end = null;
        if (!startText.isEmpty() || !endText.isEmpty()) {
            try {
                start = Integer.parseInt(startText);
                end = Integer.parseInt(endText);
            }
            catch (NumberFormatException exception) {
                prepareFailView("Enter both times in whole seconds, or leave both empty.");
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
        comment.setText("");
        refreshWarnings(saved.getWarningId());
        showCard(REVIEW);
        review.setCaretPosition(review.getDocument().getLength());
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
        warnings.setModel(new DefaultComboBoxModel<>(items.toArray(new TriggerWarning[0])));
        items.stream().filter(item -> item.getId().equals(selectedId)).findFirst()
                .ifPresent(warnings::setSelectedItem);
        showSelectedWarning();
    }

    private void showSelectedWarning() {
        TriggerWarning warning = (TriggerWarning) warnings.getSelectedItem();
        addComment.setEnabled(warning != null);
        if (warning == null) {
            review.setText("This movie has no community warnings yet.");
            return;
        }
        commentTarget.setText("Comment on " + warning.getCategory().getDisplayName()
                + " (" + timeRange(warning) + ")");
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
        return warning.getStartSeconds() + "–" + warning.getEndSeconds() + " s";
    }

    private void showCard(String name) {
        status.setText(" ");
        layout.show(cards, name);
    }

    private void clearWarning() {
        categories.setSelectedItem(null);
        severity.setSelectedItem(null);
        startSeconds.setText("");
        endSeconds.setText("");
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
