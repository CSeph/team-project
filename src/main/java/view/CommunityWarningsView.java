package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import use_case.community.CommunityWarningQueries;
import use_case.submit_warning.SubmitWarningInputBoundary;
import use_case.submit_warning.SubmitWarningInputData;
import use_case.submit_warning.SubmitWarningOutputBoundary;
import use_case.submit_warning.SubmitWarningOutputData;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.ListSelectionModel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.ParseException;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.function.Function;

/** Movie-specific community warning and review forms. */
public final class CommunityWarningsView extends JPanel implements SubmitWarningOutputBoundary {
    private static final String REVIEW = "Review";
    private static final String WARNING = "Warning";
    private static final String DETAILS = "Details";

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
    private final TimePicker startTime = new TimePicker("Start time");
    private final TimePicker endTime = new TimePicker("End time");
    private final WarningDescriptionEditor description = new WarningDescriptionEditor();
    private final WarningDetailsView warningDetails;

    private SubmitWarningInputBoundary submitWarning;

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

        setBackground(CommunityFormStyle.PAGE);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        severity.setSelectedItem(null);
        cards.add(reviewForm(), REVIEW);
        cards.add(warningForm(), WARNING);
        warningDetails = new WarningDetailsView(() -> showCard(REVIEW), canContribute(), submitAccuracy);
        cards.add(warningDetails, DETAILS);
        add(cards, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        categories.setModel(new DefaultComboBoxModel<>(queries.listCategories().toArray(new TriggerCategory[0])));
        categories.setSelectedItem(null);
        refreshWarnings(null);
    }

    public void setSubmitWarning(SubmitWarningInputBoundary submitWarning) {
        this.submitWarning = submitWarning;
    }

    /** Opens a new warning form for the movie associated with this view. */
    public void openSubmitForm() {
        if (!requireSignIn()) {
            return;
        }
        showCard(WARNING);
    }

    /** Opens details and optional accuracy feedback for a warning on this movie. */
    public void openReviewForm(String warningId) {
        refreshWarnings(warningId);
        TriggerWarning selected = warnings.getSelectedValue();
        if (selected == null || !selected.getId().equals(warningId)) {
            warnings.clearSelection();
            showCard(REVIEW);
            prepareFailView("This trigger warning is unavailable for this movie.");
            return;
        }
        warningDetails.display(selected, timeRange(selected), confidenceScore.apply(warningId));
        showCard(DETAILS);
    }

    private JPanel reviewForm() {
        JPanel panel = form("Community warnings");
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
        panel.add(actions(CommunityFormStyle.action(button("Add warning", this::openSubmitForm), true),
                CommunityFormStyle.action(openReview, false)));
        return panel;
    }

    private JPanel warningForm() {
        JPanel panel = form("Add Trigger Warning");
        DefaultListCellRenderer categoryLabel = new DefaultListCellRenderer();
        categoryLabel.putClientProperty("html.disable", Boolean.TRUE);
        categories.setRenderer(categoryLabel);
        JPanel options = fieldsRow(panel);
        field(fieldColumn(options), "Category", categories);
        field(fieldColumn(options), "Severity", severity);
        options.setMaximumSize(new Dimension(Integer.MAX_VALUE, options.getPreferredSize().height));
        JPanel timestamps = fieldsRow(panel);
        field(fieldColumn(timestamps), "Start time (HH:mm:ss)", startTime);
        field(fieldColumn(timestamps), "End time (HH:mm:ss)", endTime);
        timestamps.setMaximumSize(new Dimension(Integer.MAX_VALUE, timestamps.getPreferredSize().height));
        field(panel, "Warning description", new JScrollPane(description));
        panel.add(actions(new JButton(description.undoAction())));
        panel.add(actions(CommunityFormStyle.action(button("Submit warning", this::submitWarning), true),
                button("Cancel", () -> {
                    clearWarning();
                    showCard(REVIEW);
                })));
        return panel;
    }

    private boolean canContribute() {
        return authorId != null && !authorId.isBlank();
    }

    private boolean requireSignIn() {
        if (canContribute()) {
            return true;
        }
        prepareFailView("Sign in to submit a trigger warning.");
        return false;
    }

    private void submitWarning() {
        if (!requireSignIn()) {
            return;
        }
        int start;
        int end;
        try {
            start = startTime.seconds();
            end = endTime.seconds();
        } catch (ParseException exception) {
            prepareFailView("Enter valid start and end times from 00:00:00 to 23:59:59.");
            return;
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
    public void prepareFailView(String message) {
        status.setText(message);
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
        review.setText(warning.getSeverity().name() + " · " + warning.getDescription());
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

    private void showCard(String name) {
        status.setText(" ");
        layout.show(cards, name);
    }

    private void clearWarning() {
        categories.setSelectedItem(null);
        severity.setSelectedItem(null);
        startTime.reset();
        endTime.reset();
        description.clearDraft();
    }

    private static JPanel form(String title) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.PAGE_AXIS));
        form.setBackground(CommunityFormStyle.SURFACE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel heading = new JLabel(title);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 22f));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(heading);
        form.add(Box.createVerticalStrut(8));
        return form;
    }

    private static JPanel fieldsRow(JPanel form) {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(row);
        return row;
    }

    private static JPanel fieldColumn(JPanel row) {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.PAGE_AXIS));
        column.setOpaque(false);
        row.add(column);
        return column;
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
        form.add(Box.createVerticalStrut(8));
    }

    private static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(rows, 36);
        area.setBackground(CommunityFormStyle.FIELD);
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
        row.setOpaque(false);
        for (JButton button : buttons) {
            row.add(button);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private static final class TimePicker extends JPanel {
        private final JSpinner hours;
        private final JSpinner minutes;
        private final JSpinner seconds;

        TimePicker(String label) {
            super(new FlowLayout(FlowLayout.LEADING, 3, 0));
            setOpaque(false);
            hours = spinner(label + " hours", 23);
            minutes = spinner(label + " minutes", 59);
            seconds = spinner(label + " seconds", 59);
            add(hours);
            add(new JLabel(":"));
            add(minutes);
            add(new JLabel(":"));
            add(seconds);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
        }

        private static JSpinner spinner(String label, int max) {
            JSpinner spinner = new JSpinner(new SpinnerNumberModel(0, 0, max, 1));
            JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "00");
            editor.getTextField().setColumns(2);
            editor.getTextField().setFocusLostBehavior(JFormattedTextField.PERSIST);
            editor.getTextField().getAccessibleContext().setAccessibleName(label);
            spinner.setEditor(editor);
            spinner.getAccessibleContext().setAccessibleName(label);
            spinner.addMouseWheelListener(event -> {
                try {
                    int value = readValue(spinner) - event.getWheelRotation();
                    spinner.setValue(Math.max(0, Math.min(max, value)));
                } catch (ParseException exception) {
                    spinner.getToolkit().beep();
                }
            });
            return spinner;
        }

        private static int readValue(JSpinner spinner) throws ParseException {
            JSpinner.NumberEditor editor = (JSpinner.NumberEditor) spinner.getEditor();
            if (!editor.getTextField().getText().matches("[0-9]{1,2}")) {
                throw new ParseException("Expected one or two digits", 0);
            }
            spinner.commitEdit();
            return (Integer) spinner.getValue();
        }

        int seconds() throws ParseException {
            return readValue(hours) * 3600 + readValue(minutes) * 60 + readValue(seconds);
        }

        void reset() {
            for (JSpinner spinner : List.of(hours, minutes, seconds)) {
                spinner.setValue(0);
                ((JSpinner.NumberEditor) spinner.getEditor()).getTextField().setValue(0);
            }
        }
    }

}
