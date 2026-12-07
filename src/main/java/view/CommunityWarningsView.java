package view;

import entity.SeverityThreshold;
import entity.TriggerCategory;
import entity.TriggerWarning;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntSupplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.community.CommunityWarningQueries;
import use_case.submit_warning.SubmitWarningInputBoundary;
import use_case.submit_warning.SubmitWarningInputData;
import use_case.submit_warning.SubmitWarningOutputBoundary;
import use_case.submit_warning.SubmitWarningOutputData;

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
  private final JPanel reviewPage;
  private final JLabel status = new JLabel(" ");

  private final JList<TriggerWarning> warnings = new JList<>();
  private final JTextArea review = textArea(8);
  private final JButton openReview =
      button(
          "View warning details",
          () -> {
            TriggerWarning selected = warnings.getSelectedValue();
            if (selected != null) {
              openReviewForm(selected.getId());
            }
          });

  private final JComboBox<TriggerCategory> categories = new JComboBox<>();
  private final JComboBox<SeverityThreshold> severity = new JComboBox<>(SeverityThreshold.values());
  private final TimePicker startTime = new TimePicker("Start time");
  private final TimePicker endTime = new TimePicker("End time");
  private final JCheckBox anonymous = new JCheckBox("Post anonymously");
  private final JCheckBox containsSpoilers = new JCheckBox("Contains spoilers");
  private final WarningDescriptionEditor description = new WarningDescriptionEditor();
  private final WarningDetailsView warningDetails;
  private final Drafts drafts;
  private final Draft emptyDraft;
  private Draft savedDraft;
  private String visibleCard = REVIEW;

  private SubmitWarningInputBoundary submitWarning;
  private Runnable successfulSubmissionAction = () -> {};
  private Runnable cancelSubmissionAction = () -> {};
  private Runnable returnToMovieAction;

  /** Available accuracy judgments for the start or end of a submitted warning. */
  public enum TimingReview {
    GOOD,
    TOO_EARLY,
    TOO_LATE
  }

  /** Available judgments for a warning's description or severity. */
  public enum AccuracyReview {
    ACCURATE,
    INACCURATE
  }

  /** Callback supplied by the application when accuracy-review submission is connected. */
  @FunctionalInterface
  public interface AccuracyReviewAction {
    /** Each unanswered field is null. */
    void submit(
        String warningId,
        TimingReview startTime,
        TimingReview endTime,
        AccuracyReview description,
        AccuracyReview severity);
  }

  /**
   * Creates warning controls with a temporary in-memory draft store.
   *
   * @param movieId selected movie identity
   * @param authorId signed-in author identity, or null for a guest
   * @param queries source of this movie's community categories and warnings
   */
  public CommunityWarningsView(String movieId, String authorId, CommunityWarningQueries queries) {
    this(movieId, authorId, queries, new Drafts());
  }

  /**
   * Creates warning controls using the application's account-and-movie draft store.
   *
   * @param movieId selected movie identity
   * @param authorId signed-in author identity, or null for a guest
   * @param queries source of community categories and warnings
   * @param drafts store used to save and restore unfinished warning forms
   */
  public CommunityWarningsView(
      String movieId, String authorId, CommunityWarningQueries queries, Drafts drafts) {
    this(movieId, authorId, queries, warningId -> OptionalInt.empty(), null, drafts);
  }

  /** Accepts a community confidence percentage and a review action when available. */
  public CommunityWarningsView(
      String movieId,
      String authorId,
      CommunityWarningQueries queries,
      Function<String, OptionalInt> confidenceScore,
      AccuracyReviewAction submitAccuracy) {
    this(movieId, authorId, queries, confidenceScore, submitAccuracy, new Drafts());
  }

  /** Connects movie reports, review actions and draft storage to the community screen. */
  public CommunityWarningsView(
      String movieId,
      String authorId,
      CommunityWarningQueries queries,
      Function<String, OptionalInt> confidenceScore,
      AccuracyReviewAction submitAccuracy,
      Drafts drafts) {
    super(new BorderLayout(0, 8));
    this.movieId = movieId;
    this.authorId = authorId;
    this.queries = queries;
    this.confidenceScore = confidenceScore;
    this.drafts = drafts;

    setBackground(CommunityFormStyle.PAGE);
    setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    severity.setSelectedItem(null);
    reviewPage = reviewForm();
    cards.add(reviewPage, REVIEW);
    cards.add(warningForm(), WARNING);
    warningDetails =
        new WarningDetailsView(() -> showCard(REVIEW), canContribute(), submitAccuracy);
    cards.add(warningDetails, DETAILS);
    add(cards, BorderLayout.CENTER);
    add(status, BorderLayout.SOUTH);
    categories.setModel(
        new DefaultComboBoxModel<>(queries.listCategories().toArray(new TriggerCategory[0])));
    categories.setSelectedItem(null);
    emptyDraft = captureDraft();
    if (!refreshWarnings(null)) {
      prepareFailView("Community warnings could not be loaded. Reopen this page to retry.");
    }
  }

  /** Runs after a new report is saved. */
  public void setSuccessfulSubmissionAction(Runnable action) {
    successfulSubmissionAction = java.util.Objects.requireNonNull(action);
  }

  /** Runs after cancelling the warning submission form. */
  public void setCancelSubmissionAction(Runnable action) {
    cancelSubmissionAction = java.util.Objects.requireNonNull(action);
  }

  /**
   * Uses the movie page for review completion, cancellation, Back, and successful deletion.
   *
   * @param action navigation callback capturing the movie whose warning is being edited
   */
  public void setReturnToMovieAction(Runnable action) {
    returnToMovieAction = java.util.Objects.requireNonNull(action);
    warningDetails.setReturnToMovieAction(action);
    cards.remove(reviewPage);
  }

  /** Connects the details button to the signed-in account’s like action. */
  public void setLikeAction(Function<String, Boolean> likeAction) {
    warningDetails.setLikeAction(likeAction);
  }

  /** Connects owner-only deletion for both named and anonymous reports. */
  public void setDeleteActions(
      java.util.function.Predicate<String> ownsWarning,
      java.util.function.Predicate<String> deleteWarning) {
    warningDetails.setDeleteActions(
        ownsWarning,
        id -> {
          if (!deleteWarning.test(id)) {
            return false;
          }
          if (returnToMovieAction != null) {
            returnToMovieAction.run();
            return true;
          }
          showCard(REVIEW);
          if (refreshWarnings(null)) {
            status.setText("Warning deleted.");
          } else {
            status.setText("Warning deleted. Reopen this page to refresh the list.");
          }
          return true;
        });
  }

  public void setSubmitWarning(SubmitWarningInputBoundary submitWarning) {
    this.submitWarning = submitWarning;
  }

  /** Opens the warning form, offering to restore a saved draft for this movie. */
  public void openSubmitForm() {
    openSubmitForm(
        () ->
            chooseDraftOption("Restore your saved warning draft?", "Restore draft", "Start fresh"));
  }

  void openSubmitForm(IntSupplier choose) {
    if (!requireSignIn() || WARNING.equals(visibleCard)) {
      return;
    }
    Draft previous;
    try {
      previous = drafts.get(draftKey());
    } catch (IOException | IllegalArgumentException | JSONException error) {
      savedDraft = null;
      showCard(WARNING);
      prepareFailView("Could not read the saved warning draft.");
      return;
    }
    if (previous != null) {
      int selection = choose.getAsInt();
      if (selection == 0) {
        restoreDraft(previous);
      } else if (selection == 1) {
        if (!removeSavedDraft()) {
          return;
        }
        clearWarning();
        previous = null;
      } else {
        return;
      }
    }
    savedDraft = previous;
    showCard(WARNING);
    if (previous != null && previous.category != null && categories.getSelectedItem() == null) {
      prepareFailView("The draft’s original category is unavailable. Choose a category to submit.");
    }
  }

  /** Handles attempts to leave the Community screen for movie details. */
  public boolean confirmLeaving() {
    return confirmLeaving(
        () ->
            chooseDraftOption(
                "Save your warning draft before leaving?",
                "Keep editing",
                "Save draft",
                "Discard unsaved changes"));
  }

  boolean confirmLeaving(IntSupplier choose) {
    if (!WARNING.equals(visibleCard)) {
      return true;
    }
    // Compare against the last saved version so discarded edits leave that version intact.
    Draft current = captureDraft();
    Draft saved = savedDraft == null ? emptyDraft : savedDraft;
    if (current.equals(saved)) {
      return true;
    }
    int selection = choose.getAsInt();
    if (selection == 1) {
      try {
        drafts.put(draftKey(), current);
        savedDraft = current;
        return true;
      } catch (IOException error) {
        prepareFailView("Could not save the warning draft. Your edits are still here.");
        return false;
      }
    }
    if (selection == 2) {
      restoreDraft(saved);
      return true;
    }
    return false;
  }

  private int chooseDraftOption(String message, String... options) {
    return JOptionPane.showOptionDialog(
        this,
        message,
        "Warning draft",
        JOptionPane.DEFAULT_OPTION,
        JOptionPane.QUESTION_MESSAGE,
        null,
        options,
        options[0]);
  }

  private boolean removeSavedDraft() {
    try {
      drafts.remove(draftKey());
      savedDraft = null;
      return true;
    } catch (IOException error) {
      prepareFailView("Could not delete the saved warning draft.");
      return false;
    }
  }

  /** Scopes an unfinished report to its author and movie. */
  private List<String> draftKey() {
    return List.of(authorId, movieId);
  }

  /** Captures the raw time fields as typed, including unfinished input. */
  private Draft captureDraft() {
    TriggerCategory category = (TriggerCategory) categories.getSelectedItem();
    return new Draft(
        category == null ? null : category.getName(),
        (SeverityThreshold) severity.getSelectedItem(),
        startTime.draftValues(),
        endTime.draftValues(),
        description.getText(),
        containsSpoilers.isSelected(),
        anonymous.isSelected());
  }

  private void restoreDraft(Draft draft) {
    clearWarning();
    for (int i = 0; i < categories.getItemCount(); i++) {
      if (categories.getItemAt(i).getName().equals(draft.category)) {
        categories.setSelectedIndex(i);
        break;
      }
    }
    severity.setSelectedItem(draft.severity);
    startTime.restoreDraftValues(draft.start);
    endTime.restoreDraftValues(draft.end);
    description.loadDraft(draft.description);
    containsSpoilers.setSelected(draft.containsSpoilers);
    anonymous.setSelected(draft.anonymous);
  }

  /** Opens details and optional accuracy feedback for a warning on this movie. */
  public void openReviewForm(String warningId) {
    if (!refreshWarnings(warningId)) {
      showCard(returnToMovieAction == null ? REVIEW : DETAILS);
      prepareFailView("Community warnings could not be loaded. Reopen this page to retry.");
      return;
    }
    TriggerWarning selected = warnings.getSelectedValue();
    if (selected == null || !selected.getId().equals(warningId)) {
      warnings.clearSelection();
      showCard(returnToMovieAction == null ? REVIEW : DETAILS);
      prepareFailView("This trigger warning is unavailable for this movie.");
      return;
    }
    warningDetails.display(selected, timeRange(selected), confidenceScore);
    showCard(DETAILS);
  }

  private JPanel reviewForm() {
    final JPanel panel = form("Community warnings");
    warnings.setCellRenderer(
        new DefaultListCellRenderer() {
          @Override
          public Component getListCellRendererComponent(
              JList<?> list, Object value, int index, boolean selected, boolean focus) {
            if (value instanceof TriggerWarning) {
              TriggerWarning warning = (TriggerWarning) value;
              value =
                  warning.getCategory().getDisplayName()
                      + " · "
                      + timeRange(warning)
                      + " · "
                      + warning.getSeverity()
                      + " · "
                      + warning.getAuthorName();
            }
            putClientProperty("html.disable", Boolean.TRUE);
            final Component cell =
                super.getListCellRendererComponent(list, value, index, selected, focus);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setBackground(
                selected
                    ? SwingTheme.TINT
                    : index % 2 == 0 ? CommunityFormStyle.FIELD : CommunityFormStyle.SURFACE);
            setForeground(SwingTheme.INK);
            return cell;
          }
        });
    warnings.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    warnings.setVisibleRowCount(5);
    warnings.addListSelectionListener(
        event -> {
          if (!event.getValueIsAdjusting()) {
            showSelectedWarning();
          }
        });
    review.setEditable(false);
    field(panel, "Submitted warnings", new JScrollPane(warnings));
    JScrollPane reviews = new JScrollPane(review);
    field(panel, "Warning preview", reviews);
    panel.add(
        actions(
            CommunityFormStyle.action(button("Add warning", this::openSubmitForm), true),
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
    timestamps.setMaximumSize(
        new Dimension(Integer.MAX_VALUE, timestamps.getPreferredSize().height));
    field(panel, "Warning description", new JScrollPane(description));
    containsSpoilers.setOpaque(false);
    anonymous.setOpaque(false);
    panel.add(actions(containsSpoilers, anonymous));
    panel.add(
        actions(
            CommunityFormStyle.action(button("Submit warning", this::submitWarning), true),
            CommunityFormStyle.action(
                button(
                    "Cancel",
                    () ->
                        cancelWarning(
                            () ->
                                chooseDraftOption(
                                    "What would you like to do with the saved draft?",
                                    "Keep editing",
                                    "Keep saved draft",
                                    "Delete saved draft"))),
                false)));
    return panel;
  }

  void cancelWarning(IntSupplier choose) {
    if (savedDraft != null) {
      int selection = choose.getAsInt();
      if (selection != 1 && (selection != 2 || !removeSavedDraft())) {
        return;
      }
    }
    clearWarning();
    showCard(REVIEW);
    cancelSubmissionAction.run();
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
    if (submitWarning == null) {
      prepareFailView("Warning submission is unavailable.");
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
    submitWarning.execute(
        new SubmitWarningInputData(
            movieId,
            authorId,
            selected == null ? null : selected.getName(),
            start,
            end,
            description.getText(),
            (SeverityThreshold) severity.getSelectedItem(),
            containsSpoilers.isSelected(),
            anonymous.isSelected()));
  }

  @Override
  public void prepareSuccessView(SubmitWarningOutputData result) {
    final boolean draftRemoved = removeSavedDraft();
    clearWarning();
    // The write already succeeded, even if the subsequent list refresh fails.
    boolean refreshed =
        refreshWarnings(result.getWarningId())
            && warnings.getSelectedValue() != null
            && result.getWarningId().equals(warnings.getSelectedValue().getId());
    showCard(REVIEW);
    String message =
        refreshed
            ? result.getConfirmation()
            : "Warning submitted, but the list could not be refreshed. Reopen this page to retry.";
    if (!draftRemoved) {
      message += " The saved draft could not be deleted.";
    }
    status.setText(message);
    successfulSubmissionAction.run();
  }

  @Override
  public void prepareFailView(String message) {
    status.setText(message);
  }

  private boolean refreshWarnings(String selectedId) {
    final List<TriggerWarning> items;
    try {
      items = queries.findWarningsByMediaId(movieId);
    } catch (RuntimeException exception) {
      // Never leave an outdated warning selected that could still be opened.
      warnings.setListData(new TriggerWarning[0]);
      openReview.setEnabled(false);
      prepareFailView("Community warnings could not be loaded. Reopen this page to retry.");
      return false;
    }
    warnings.setListData(items.toArray(new TriggerWarning[0]));
    if (selectedId == null && !items.isEmpty()) {
      warnings.setSelectedIndex(0);
    } else {
      items.stream()
          .filter(item -> item.getId().equals(selectedId))
          .findFirst()
          .ifPresent(warning -> warnings.setSelectedValue(warning, true));
    }
    showSelectedWarning();
    return true;
  }

  private void showSelectedWarning() {
    TriggerWarning warning = warnings.getSelectedValue();
    openReview.setEnabled(warning != null);
    if (warning == null) {
      review.setText(
          warnings.getModel().getSize() == 0
              ? "This movie has no community warnings yet."
              : "Select a trigger warning to view its details.");
      return;
    }
    // Keep spoiler text out of the preview; only the detail view can reveal it.
    String preview =
        warning.containsSpoilers()
            ? "Spoiler hidden. Open details to reveal it."
            : warning.getDescription();
    review.setText(warning.getSeverity().name() + " · " + preview);
    review.setCaretPosition(0);
  }

  private static String timeRange(TriggerWarning warning) {
    if (warning.getStartSeconds() == null) {
      return "Entire movie";
    }
    return formatTime(warning.getStartSeconds()) + " – " + formatTime(warning.getEndSeconds());
  }

  private static String formatTime(int seconds) {
    return String.format(
        Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
  }

  private void showCard(String name) {
    status.setText(" ");
    layout.show(cards, name);
    visibleCard = name;
  }

  private void clearWarning() {
    categories.setSelectedItem(null);
    severity.setSelectedItem(null);
    startTime.reset();
    endTime.reset();
    description.clearDraft();
    containsSpoilers.setSelected(false);
    anonymous.setSelected(false);
  }

  private static JPanel form(String title) {
    // A white rounded card, like the cards on the other screens.
    JPanel form = new UiTheme.RoundedPanel(null, CommunityFormStyle.SURFACE, UiTheme.RADIUS, 0);
    form.setLayout(new BoxLayout(form, BoxLayout.PAGE_AXIS));
    form.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
    JLabel heading = new JLabel(title);
    heading.setFont(UiTheme.font(Font.BOLD, 22));
    heading.setForeground(UiTheme.TEXT);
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
    label.setFont(UiTheme.font(Font.BOLD, 13));
    label.setForeground(UiTheme.TEXT);
    label.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
    if (input instanceof JScrollPane) {
      input.setBorder(BorderFactory.createLineBorder(SwingTheme.EDGE, 1, true));
    }
    label.setLabelFor(
        input instanceof JScrollPane ? ((JScrollPane) input).getViewport().getView() : input);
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

  private static JPanel actions(JComponent... components) {
    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    row.setOpaque(false);
    for (JComponent component : components) {
      row.add(component);
    }
    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
    return row;
  }

  /** Stores warning drafts by account and movie. */
  public static final class Drafts {
    private final Map<List<String>, Draft> saved = new HashMap<>();
    private final Path folder;

    /** Creates a temporary in-memory draft store. */
    public Drafts() {
      this(null);
    }

    /**
     * Creates a draft store that can survive application restarts on this computer.
     *
     * @param folder directory for draft JSON files, or null for an in-memory store
     */
    public Drafts(Path folder) {
      this.folder = folder;
    }

    private Path file(List<String> key) {
      // Encode the two key parts separately before deriving the filename.
      byte[] encoded = new JSONArray(key).toString().getBytes(StandardCharsets.UTF_8);
      return folder.resolve(UUID.nameUUIDFromBytes(encoded) + ".json");
    }

    private Draft get(List<String> key) throws IOException {
      if (folder == null) {
        return saved.get(key);
      }
      try {
        JSONObject data = new JSONObject(Files.readString(file(key)));
        return new Draft(
            data.optString("category", null),
            data.has("severity") ? SeverityThreshold.valueOf(data.getString("severity")) : null,
            timeFields(data.getJSONArray("start")),
            timeFields(data.getJSONArray("end")),
            data.getString("description"),
            data.optBoolean("containsSpoilers"),
            data.optBoolean("anonymous"));
      } catch (NoSuchFileException missing) {
        return null;
      }
    }

    private void put(List<String> key, Draft draft) throws IOException {
      if (folder == null) {
        saved.put(key, draft);
        return;
      }
      JSONObject data =
          new JSONObject()
              .put("category", draft.category)
              .put("severity", draft.severity == null ? null : draft.severity.name())
              .put("start", new JSONArray(draft.start))
              .put("end", new JSONArray(draft.end))
              .put("description", draft.description)
              .put("containsSpoilers", draft.containsSpoilers)
              .put("anonymous", draft.anonymous);
      Files.createDirectories(folder);
      // Write to a sibling file before replacing the last good copy.
      Path temporary = Files.createTempFile(folder, "draft-", ".tmp");
      try {
        Files.writeString(temporary, data.toString());
        try {
          Files.move(
              temporary,
              file(key),
              StandardCopyOption.ATOMIC_MOVE,
              StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException error) {
          Files.move(temporary, file(key), StandardCopyOption.REPLACE_EXISTING);
        }
      } finally {
        Files.deleteIfExists(temporary);
      }
    }

    private void remove(List<String> key) throws IOException {
      if (folder == null) {
        saved.remove(key);
      } else {
        Files.deleteIfExists(file(key));
      }
    }

    private static List<String> timeFields(JSONArray data) {
      return List.of(data.getString(0), data.getString(1), data.getString(2));
    }
  }

  /** Form state used for draft persistence and unsaved-change detection. */
  private static final class Draft {
    private final String category;
    private final SeverityThreshold severity;
    private final List<String> start;
    private final List<String> end;
    private final String description;
    private final boolean containsSpoilers;
    private final boolean anonymous;

    Draft(
        String category,
        SeverityThreshold severity,
        List<String> start,
        List<String> end,
        String description,
        boolean containsSpoilers,
        boolean anonymous) {
      this.category = category;
      this.severity = severity;
      this.start = start;
      this.end = end;
      this.description = description;
      this.containsSpoilers = containsSpoilers;
      this.anonymous = anonymous;
    }

    @Override
    public boolean equals(Object object) {
      if (!(object instanceof Draft)) {
        return false;
      }
      Draft other = (Draft) object;
      return java.util.Objects.equals(category, other.category)
          && severity == other.severity
          && containsSpoilers == other.containsSpoilers
          && anonymous == other.anonymous
          && start.equals(other.start)
          && end.equals(other.end)
          && description.equals(other.description);
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hash(
          category, severity, start, end, description, containsSpoilers, anonymous);
    }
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
      spinner.addMouseWheelListener(
          event -> {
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

    List<String> draftValues() {
      return List.of(editor(hours).getText(), editor(minutes).getText(), editor(seconds).getText());
    }

    void restoreDraftValues(List<String> values) {
      editor(hours).setText(values.get(0));
      editor(minutes).setText(values.get(1));
      editor(seconds).setText(values.get(2));
    }

    private static JFormattedTextField editor(JSpinner spinner) {
      return ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
    }

    void reset() {
      for (JSpinner spinner : List.of(hours, minutes, seconds)) {
        spinner.setValue(0);
        editor(spinner).setValue(0);
      }
    }
  }
}
