package view;

import entity.movie.Movie;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.saved_movies.SavedMoviesController;
import interface_adapter.saved_movies.SavedMoviesViewModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;
import java.util.function.BiConsumer;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import use_case.movie_details.MovieDetailsInputBoundary;

/**
 * OUTPUT 2: embeddable selected-movie summary with its trigger timeline.
 *
 * <ul>
 *   <li>Input: the application supplies a metadata view model and movie-details input boundary.
 *   <li>Action: observes movie state and composes summary, poster, navigation, and report children.
 *   <li>Output: a reusable Swing panel displays movie metadata and report descriptions.
 * </ul>
 *
 * <p>SOLID — DIP: retrieval is accessed through an application-owned interface rather than HTTP
 * code. Pattern — Observer and Composite: state notifications update independent Swing child
 * components.
 */
public final class MovieMetadataPanel extends JPanel {
  private static final int GAP = 12;
  private static final int POSTER_WIDTH = 180;
  private static final int POSTER_HEIGHT = 240;
  private final MovieMetadataViewModel viewModel;
  private final MovieDetailsInputBoundary input;
  private final JLabel title = new JLabel("Select a movie");
  private final JLabel poster = new JLabel("No poster available", SwingConstants.CENTER);
  private final JLabel status = new JLabel(" ");
  private final JLabel savedMovieStatus = new JLabel(" ");
  private final JButton addWarningButton = new JButton("＋  Add trigger warning");
  private final JButton analyzeSubtitlesButton = new JButton("Analyze subtitles");
  private final JPanel reportActions = new JPanel(new FlowLayout(FlowLayout.CENTER, GAP, 4));
  private final JButton saveMovieButton = new JButton("Save this movie");
  private final JTextArea description = textArea("description");
  private final JTextArea metadata = textArea("metadata");
  private final JPanel pageContent = new ScrollableColumn();
  private final JScrollPane pageBody;
  private TriggerTimelinePanel triggerTimelinePanel;
  private Supplier<String> timelineUsername = () -> null;
  private String lastTimelineMediaId;
  private String lastDisplayedMovieId;
  private Runnable backAction = () -> {};
  private Runnable savingUnavailableAction;
  private SavedMoviesController savedMoviesController;
  private SavedMoviesViewModel savedMoviesViewModel;

  /**
   * Constructs the embeddable selected-movie output panel.
   *
   * <ul>
   *   <li>Input: the composition root supplies observable metadata state and a details input
   *       boundary.
   *   <li>Action: assembles the metadata summary and an independent report child.
   *   <li>Output: the panel can be embedded in a teammate's Swing layout.
   * </ul>
   *
   * <p>SOLID — DIP: movie retrieval depends on an application-owned input boundary. Pattern —
   * Composite: summary and report components form one embeddable view.
   *
   * @param viewModel presentation state updated by the metadata presenter
   * @param input details input port invoked when a movie is selected
   */
  public MovieMetadataPanel(MovieMetadataViewModel viewModel, MovieDetailsInputBoundary input) {
    this(viewModel, input, null);
  }

  /**
   * Constructs the same metadata view with an injectable report-description destination.
   *
   * <ul>
   *   <li>Input: a composition root or test supplies metadata state, input port, and an optional
   *       callback.
   *   <li>Action: registers a state observer and delegates report presentation to its child panel.
   *   <li>Output: metadata changes appear in the view and report selections reach the supplied
   *       callback.
   * </ul>
   *
   * <p>SOLID — SRP: the parent presents metadata while its child owns report interactions. Pattern
   * — Observer and Composite: state notifications update a hierarchy of Swing children.
   *
   * @param viewModel presentation state updated by the metadata presenter
   * @param input application boundary for loading a selected movie
   * @param descriptionViewer report callback, or null for the standard Swing dialog
   */
  MovieMetadataPanel(
      MovieMetadataViewModel viewModel,
      MovieDetailsInputBoundary input,
      BiConsumer<String, String> descriptionViewer) {
    this.viewModel = Objects.requireNonNull(viewModel);
    this.input = Objects.requireNonNull(input);
    setName("movieMetadataPanel");
    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    title.setName("movieTitle");
    title.setFont(UiTheme.font(Font.BOLD, 28f));
    title.setForeground(UiTheme.NAVY);
    poster.setName("moviePoster");
    poster.setPreferredSize(new Dimension(POSTER_WIDTH, POSTER_HEIGHT));
    poster.setOpaque(true);
    poster.setBackground(UiTheme.NAVY_LIGHT);
    poster.setForeground(java.awt.Color.WHITE);
    poster.setFont(UiTheme.font(Font.BOLD, 16f));
    status.setName("movieStatus");
    final JButton back = new JButton("Back to search");
    back.addActionListener(event -> backAction.run());
    add(
        new TopBar(
            "Trigger Warning", UiTheme.flatButton(back, UiTheme.BLUE_TEXT, UiTheme.BLUE_SOFT)),
        BorderLayout.NORTH);
    final JPanel text = new JPanel();
    text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
    text.setOpaque(false);
    final JLabel descriptionHeading = UiTheme.label("Overview", Font.BOLD, 15f, UiTheme.NAVY);
    final JLabel detailsHeading = UiTheme.label("Movie details", Font.BOLD, 15f, UiTheme.NAVY);
    title.setAlignmentX(LEFT_ALIGNMENT);
    descriptionHeading.setAlignmentX(LEFT_ALIGNMENT);
    detailsHeading.setAlignmentX(LEFT_ALIGNMENT);
    description.setAlignmentX(LEFT_ALIGNMENT);
    metadata.setAlignmentX(LEFT_ALIGNMENT);
    description.setBackground(UiTheme.CARD);
    metadata.setBackground(UiTheme.CARD);
    description.setForeground(UiTheme.TEXT);
    metadata.setForeground(UiTheme.MUTED);
    text.add(title);
    text.add(Box.createVerticalStrut(12));
    text.add(descriptionHeading);
    text.add(Box.createVerticalStrut(6));
    text.add(description);
    text.add(Box.createVerticalStrut(14));
    text.add(detailsHeading);
    text.add(Box.createVerticalStrut(4));
    text.add(metadata);
    final JPanel summary = UiTheme.card(new BorderLayout(GAP, GAP));
    summary.setAlignmentX(LEFT_ALIGNMENT);
    reportActions.setName("movieReportActions");
    summary.add(poster, BorderLayout.WEST);
    summary.add(text, BorderLayout.CENTER);
    addWarningButton.setName("addTriggerWarningButton");
    addWarningButton.setVisible(false);
    reportActions.add(CommunityFormStyle.action(addWarningButton, true));
    analyzeSubtitlesButton.setName("analyzeSubtitlesButton");
    analyzeSubtitlesButton.setVisible(false);
    reportActions.add(CommunityFormStyle.action(analyzeSubtitlesButton, false));
    reportActions.setOpaque(false);
    summary.add(reportActions, BorderLayout.SOUTH);
    pageContent.setLayout(new GridBagLayout());
    pageContent.setBackground(UiTheme.PAGE);
    pageContent.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    pageContent.add(summary, sectionConstraints(0, 0.0, new Insets(0, 0, GAP, 0)));
    pageBody = new JScrollPane(pageContent);
    pageBody.setName("moviePageBody");
    pageBody.setBorder(BorderFactory.createEmptyBorder());
    pageBody.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
    pageBody.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    pageBody.getViewport().setBackground(UiTheme.PAGE);
    pageBody.getVerticalScrollBar().setUnitIncrement(18);
    add(pageBody, BorderLayout.CENTER);
    final JPanel footer = new JPanel(new BorderLayout());
    final JPanel messages = new JPanel();
    messages.setLayout(new BoxLayout(messages, BoxLayout.Y_AXIS));
    messages.add(status);
    savedMovieStatus.setName("savedMovieStatus");
    messages.add(savedMovieStatus);
    footer.add(messages, BorderLayout.CENTER);
    saveMovieButton.setName("saveMovieButton");
    saveMovieButton.setVisible(false);
    saveMovieButton.setEnabled(false);
    saveMovieButton.addActionListener(event -> changeSavedMovie());
    footer.add(saveMovieButton, BorderLayout.EAST);
    add(footer, BorderLayout.SOUTH);
    viewModel.addListener(this::refresh);
    refresh();
  }

  /**
   * Requests metadata for a movie selected by a parent view.
   *
   * <ul>
   *   <li>Input: the search or profile card selection supplies a provider movie ID.
   *   <li>Action: starts optional membership loading and invokes the details boundary on Swing.
   *   <li>Output: results reach the metadata and optional saved-movie presentation models.
   * </ul>
   *
   * <p>SOLID — DIP: the view invokes a boundary without knowing the API or persistence adapter.
   * Pattern — Observer role: requests data that will later notify this view.
   *
   * @param id provider ID supplied by the selected movie card
   */
  public void showMovie(String id) {
    final Runnable load =
        () -> {
          if (savedMoviesController != null && savingUnavailableAction == null) {
            savedMoviesController.load(id);
          }
          input.execute(id);
        };
    if (SwingUtilities.isEventDispatchThread()) {
      load.run();
    } else {
      SwingUtilities.invokeLater(load);
    }
  }

  /**
   * Supplies the parent-owned navigation action for the Back button.
   *
   * <ul>
   *   <li>Input: the application composition root provides a navigation callback.
   *   <li>Action: stores the action without depending on a particular frame or card manager.
   *   <li>Output: button clicks invoke the parent's callback.
   * </ul>
   *
   * <p>SOLID — OCP: another parent can change navigation without modifying this panel. Pattern —
   * Composite role: lets the embedding parent control navigation.
   *
   * @param action callback supplied by the embedding application
   */
  public void setBackAction(Runnable action) {
    backAction = Objects.requireNonNull(action);
  }

  /**
   * Connects optional account-specific saving without changing standalone metadata use.
   *
   * <ul>
   *   <li>Input: the movie composition root supplies a saved-movie controller and observable state.
   *   <li>Action: registers the membership observer and enables the account action when ready.
   *   <li>Output: the bottom-right button delegates edits and displays committed membership.
   * </ul>
   *
   * <p>SOLID — OCP: embedding applications can add saving without changing retrieval. Pattern —
   * Observer: saved-state notifications update only the account controls.
   *
   * @param controller saved-movie input adapter supplied by composition
   * @param model observable saved-movie status supplied by composition
   */
  public void setSavedMoviesController(
      SavedMoviesController controller, SavedMoviesViewModel model) {
    savingUnavailableAction = null;
    savedMoviesController = Objects.requireNonNull(controller);
    savedMoviesViewModel = Objects.requireNonNull(model);
    model.addListener(this::refreshSavedMovie);
    refreshSavedMovie();
  }

  /**
   * Shows a parent-provided placeholder until profile-backed saving is connected.
   *
   * <ul>
   *   <li>Input: movie composition supplies its existing informational-dialog action.
   *   <li>Action: bypasses saved-membership lookup and invokes only that action on Save.
   *   <li>Output: the selected movie remains visible without account or persistence requests.
   * </ul>
   *
   * <p>SOLID: OCP selects pending behavior through an injected callback. Pattern: Strategy keeps
   * dialog presentation with the embedding application.
   *
   * @param action parent-owned action explaining that saving has not been connected yet
   */
  public void setSavingUnavailableAction(Runnable action) {
    savingUnavailableAction = Objects.requireNonNull(action);
    refreshSavedMovie();
  }

  /**
   * Delegates a saved-membership edit for the currently displayed movie.
   *
   * <ul>
   *   <li>Input: a click on the enabled save/remove button and the current metadata snapshot.
   *   <li>Action: requests saving or removal through the controller using confirmed membership.
   *   <li>Output: the saved-movie use case publishes the persistence outcome to its view model.
   * </ul>
   *
   * <p>SOLID — SRP: the view selects an action while the use case owns persistence. Pattern —
   * Observer role: the resulting status is rendered when the model notifies this panel.
   */
  private void changeSavedMovie() {
    if (!saveMovieButton.isEnabled()) {
      return;
    }
    if (savingUnavailableAction != null) {
      savingUnavailableAction.run();
      return;
    }
    if (savedMoviesController == null) {
      return;
    }
    final Movie movie = viewModel.getMovie();
    if (movie != null && !viewModel.isLoading() && !movie.getId().equals(lastDisplayedMovieId)) {
      lastDisplayedMovieId = movie.getId();
      pageBody.getViewport().setViewPosition(new java.awt.Point(0, 0));
    }
    if (movie != null) {
      if (savedMoviesViewModel.isSaved()) {
        savedMoviesController.remove(movie.getId());
      } else {
        savedMoviesController.save(movie);
      }
    }
  }

  private static final class ScrollableColumn extends JPanel implements Scrollable {
    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
      return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
      return Math.max(18, visibleRect.height - 18);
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

  /**
   * Renders the account action independently of the larger metadata and report components.
   *
   * <ul>
   *   <li>Input: a saved-state or metadata notification from either observed view model.
   *   <li>Action: matches movie identities and disables actions while status is unknown or busy.
   *   <li>Output: the button label, enabled state, and persistence-error message update on Swing.
   * </ul>
   *
   * <p>SOLID — SRP: account-control rendering does not reload posters or reports. Pattern —
   * Observer: this listener consumes presentation-state changes.
   */
  private void refreshSavedMovie() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refreshSavedMovie);
      return;
    }
    if (savingUnavailableAction != null) {
      saveMovieButton.setVisible(true);
      saveMovieButton.setText("Save this movie");
      saveMovieButton.setEnabled(
          viewModel.getMovie() != null
              && !viewModel.isLoading()
              && viewModel.getErrorMessage() == null);
      savedMovieStatus.setText(" ");
      return;
    }
    final SavedMoviesViewModel model = savedMoviesViewModel;
    saveMovieButton.setVisible(model != null);
    final Movie movie = viewModel.getMovie();
    final boolean current =
        model != null && movie != null && movie.getId().equals(model.getMovieId());
    saveMovieButton.setText(current && model.isSaved() ? "Remove from saved" : "Save this movie");
    saveMovieButton.setEnabled(
        current && !viewModel.isLoading() && !model.isBusy() && model.isLoaded());
    savedMovieStatus.setText(
        model == null || model.getErrorMessage() == null
            ? " "
            : plainLabel(model.getErrorMessage()));
  }

  /** Connects report actions to the currently displayed movie. */
  public void setReportActions(Consumer<String> addReport, Consumer<String> viewReports) {
    connectReportAction(addWarningButton, addReport);
    refresh();
  }

  /** Connects the "Analyze subtitles" button; it receives the movie's id and title. */
  public void setAnalyzeAction(BiConsumer<String, String> analyze) {
    analyzeSubtitlesButton.setVisible(true);
    for (var listener : analyzeSubtitlesButton.getActionListeners()) {
      analyzeSubtitlesButton.removeActionListener(listener);
    }
    analyzeSubtitlesButton.addActionListener(
        event -> {
          final Movie movie = viewModel.getMovie();
          if (movie != null && !viewModel.isLoading()) {
            analyze.accept(movie.getId(), movie.getTitle());
          }
        });
    refresh();
  }

  /** Retains the earlier embedding API while callers migrate to report terminology. */
  @Deprecated
  public void setCommunityActions(Consumer<String> addReport, Consumer<String> viewReports) {
    setReportActions(addReport, viewReports);
  }

  /** Adds the timeline below the movie summary. */
  public void setTriggerTimelinePanel(
      TriggerTimelinePanel panel, Supplier<String> currentUsername) {
    triggerTimelinePanel = Objects.requireNonNull(panel);
    timelineUsername = Objects.requireNonNull(currentUsername);
    pageContent.add(panel, sectionConstraints(1, 1.0, new Insets(0, 0, 0, 0)));
    pageContent.revalidate();
    pageContent.repaint();
    refresh();
  }

  private static GridBagConstraints sectionConstraints(int row, double weighty, Insets insets) {
    final GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = row;
    constraints.weightx = 1.0;
    constraints.weighty = weighty;
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.anchor = GridBagConstraints.NORTH;
    constraints.insets = insets;
    return constraints;
  }

  private void connectReportAction(JButton button, Consumer<String> action) {
    for (var listener : button.getActionListeners()) {
      button.removeActionListener(listener);
    }
    button.setVisible(action != null);
    if (action == null) {
      return;
    }
    button.addActionListener(
        event -> {
          final Movie movie = viewModel.getMovie();
          if (movie != null && !viewModel.isLoading()) {
            action.accept(movie.getId());
          }
        });
  }

  /**
   * Renders the newest presentation snapshot after a model notification.
   *
   * <ul>
   *   <li>Input: the metadata view model notifies its registered observer.
   *   <li>Action: updates text, poster, report child, and loading or failure status on Swing's
   *       thread.
   *   <li>Output: the selected-movie panel displays the current result without stale rows.
   * </ul>
   *
   * <p>SOLID — SRP: rendering remains separate from retrieving movie information. Pattern —
   * Observer: this listener renders changes published by the view model.
   */
  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final Movie movie = viewModel.getMovie();
    if (triggerTimelinePanel != null) {
      triggerTimelinePanel.setVisible(movie != null && !viewModel.isLoading());
    }
    if (movie == null || viewModel.isLoading()) {
      lastTimelineMediaId = null;
    } else if (triggerTimelinePanel != null && !movie.getId().equals(lastTimelineMediaId)) {
      lastTimelineMediaId = movie.getId();
      final String mediaId = movie.getId();
      final String username = timelineUsername.get();
      pageBody.getViewport().setViewPosition(new java.awt.Point(0, 0));
      ForkJoinPool.commonPool().execute(() -> triggerTimelinePanel.showTimeline(mediaId, username));
    }
    final boolean canOpenMovie = movie != null && !viewModel.isLoading();
    addWarningButton.setEnabled(canOpenMovie);
    analyzeSubtitlesButton.setEnabled(canOpenMovie);
    title.setText(movie == null ? "Select a movie" : plainLabel(movie.getTitle()));
    description.setText(movie == null ? "" : movie.getOverview());
    metadata.setText(movie == null ? "" : metadataText(movie));
    description.setCaretPosition(0);
    metadata.setCaretPosition(0);
    PosterImages.load(
        poster, movie == null ? null : movie.getPosterUrl(), POSTER_WIDTH, POSTER_HEIGHT);
    if (viewModel.isLoading()) {
      status.setText("Loading movie information…");
    } else if (viewModel.getErrorMessage() != null) {
      status.setText(plainLabel(viewModel.getErrorMessage()));
    } else if (movie != null && "unavailable".equals(movie.getWarningFetchStatus())) {
      status.setText(
          plainLabel(
              movie.getWarnings().isEmpty()
                  ? "Movie loaded; detailed trigger reports are unavailable. "
                      + movie.getWarningFetchMessage()
                  : "Detailed trigger reports are unavailable; provider category totals are "
                      + "shown."));
    } else if (movie != null && "not_requested".equals(movie.getWarningFetchStatus())) {
      status.setText("Reports have not been requested for this movie.");
    } else {
      status.setText(movie == null ? " " : "Trigger totals are shown in the timeline below.");
    }
    refreshSavedMovie();
  }

  /**
   * Formats provider metadata using audience-friendly field labels.
   *
   * <ul>
   *   <li>Input: the selected immutable movie comes from the metadata view model.
   *   <li>Action: formats available descriptive fields while omitting technical identifiers.
   *   <li>Output: the returned text populates the Details text area.
   * </ul>
   *
   * <p>SOLID — SRP: metadata formatting is isolated from layout and retrieval. Pattern — Composite
   * role: prepares content for the summary child.
   *
   * @param movie selected movie supplied by the presenter
   * @return readable details for the metadata text area
   */
  private static String metadataText(Movie movie) {
    final StringBuilder result = new StringBuilder();
    final Map<String, Object> fields = movie.getApiData();
    detail(result, "Name", movie.getTitle());
    detail(result, "Release Year", movie.getReleaseYear() > 0 ? movie.getReleaseYear() : "-");
    detail(result, "Category", fields.get("itemTypeName"));
    final StringBuilder genres = new StringBuilder();
    for (String genre : movie.getGenres()) {
      if (!genre.isBlank()) {
        if (genres.length() > 0) {
          genres.append(", ");
        }
        genres.append(capitalizedWords(genre));
      }
    }
    detail(result, "Genre", genres);
    if (nonnegativeNumber(fields.get("runtimeMinutes"))) {
      detail(result, "Runtime", fields.get("runtimeMinutes") + " Minutes");
    } else if (nonnegativeNumber(fields.get("runtimeSeconds"))) {
      detail(result, "Runtime", fields.get("runtimeSeconds") + " Seconds");
    }
    if (nonnegativeNumber(fields.get("numRatings"))) {
      detail(result, "Ratings", fields.get("numRatings"));
    }
    if (nonnegativeNumber(fields.get("numComments"))) {
      detail(result, "Comments", fields.get("numComments"));
    }
    return result.toString();
  }

  /**
   * Appends a single labeled metadata value.
   *
   * <ul>
   *   <li>Input: the metadata formatter supplies its buffer, consumer label, and provider value.
   *   <li>Action: replaces a missing or blank value with a dash and appends a line.
   *   <li>Output: the buffer is consumed by the Details text area.
   * </ul>
   *
   * <p>SOLID — SRP: this helper consistently formats one field. Pattern — Composite role: supplies
   * text for the summary child.
   *
   * @param output buffer owned by the metadata formatter
   * @param label audience-friendly field name
   * @param value provider value, or null if unavailable
   */
  private static void detail(StringBuilder output, String label, Object value) {
    final String text = value == null ? "" : value.toString();
    output.append(label).append(": ").append(text.isBlank() ? "-" : text).append('\n');
  }

  /**
   * Recognizes numeric metadata suitable for runtime or count display.
   *
   * <ul>
   *   <li>Input: the metadata formatter supplies a native provider value.
   *   <li>Action: checks that the value is numeric, finite, and nonnegative.
   *   <li>Output: the formatter uses the result to include or omit an optional field.
   * </ul>
   *
   * <p>SOLID — SRP: numeric presentation validation remains independent of field layout. Pattern —
   * Composite role: validates content shown by the summary child.
   *
   * @param value native value from the selected movie metadata
   * @return whether the value can be displayed as a runtime or count
   */
  private static boolean nonnegativeNumber(Object value) {
    return value instanceof Number
        && Double.isFinite(((Number) value).doubleValue())
        && ((Number) value).doubleValue() >= 0;
  }

  /**
   * Capitalizes genre words for the Details display.
   *
   * <ul>
   *   <li>Input: the metadata formatter supplies a nonblank genre label from the movie.
   *   <li>Action: capitalizes each word using a fixed locale.
   *   <li>Output: the returned label is appended to the displayed genre list.
   * </ul>
   *
   * <p>SOLID — SRP: word capitalization has no retrieval or layout responsibility. Pattern —
   * Composite role: prepares text for a summary child.
   *
   * @param value nonblank genre label supplied by the movie
   * @return the genre text with capitalized words
   */
  private static String capitalizedWords(String value) {
    final StringBuilder result = new StringBuilder();
    for (String word : value.trim().split("\\s+")) {
      if (result.length() > 0) {
        result.append(' ');
      }
      result.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
    }
    return result.toString();
  }

  /**
   * Preserves the existing description-content embedding seam.
   *
   * <ul>
   *   <li>Input: an embedding caller or headless test supplies complete report text.
   *   <li>Action: delegates construction to the report component that owns description
   *       presentation.
   *   <li>Output: the returned Swing panel contains the full wrapped description.
   * </ul>
   *
   * <p>SOLID — SRP: report-content creation stays inside the report component. Pattern — Composite:
   * returns a reusable child without constructing a window.
   *
   * @param text complete report description, or null if absent
   * @return the report component's read-only description panel
   */
  static JPanel descriptionContent(String text) {
    return MovieReportsPanel.descriptionContent(text);
  }

  /**
   * Creates a named, read-only text child for the metadata summary.
   *
   * <ul>
   *   <li>Input: the summary construction supplies an accessibility and testing identifier.
   *   <li>Action: configures consistent text wrapping and editing behavior.
   *   <li>Output: the area is embedded in a summary scroll pane.
   * </ul>
   *
   * <p>SOLID — SRP: shared text-widget setup is kept in one helper. Pattern — Composite role:
   * constructs a leaf used by the metadata panel.
   *
   * @param name identifier assigned by the parent view
   * @return a configured text area ready for summary content
   */
  private static JTextArea textArea(String name) {
    final JTextArea area = new JTextArea(5, 40);
    area.setName(name);
    area.setEditable(false);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    return area;
  }

  /**
   * Escapes provider text before it reaches a Swing label.
   *
   * <ul>
   *   <li>Input: the title or status renderer supplies nonnull movie or error text.
   *   <li>Action: escapes markup characters before wrapping the text for JLabel rendering.
   *   <li>Output: the returned string is assigned to a title or status label.
   * </ul>
   *
   * <p>SOLID — SRP: label escaping is separate from metadata retrieval. Pattern — Composite role:
   * prepares safe text for label leaves.
   *
   * @param value provider title or status text to display
   * @return escaped label text
   */
  private static String plainLabel(String value) {
    // JLabel interprets an API string starting with <html> as markup unless explicitly escaped.
    return "<html>"
        + value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        + "</html>";
  }
}
