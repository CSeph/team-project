package view;

import entity.movie.Movie;
import entity.movie.MovieWarning;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.saved_movies.SavedMoviesController;
import interface_adapter.saved_movies.SavedMoviesViewModel;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import use_case.movie_details.MovieDetailsInputBoundary;

/**
 * OUTPUT 2: embeddable selected-movie metadata panel, ready for a teammate's CardLayout or frame.
 * Supply the asynchronous controller as its input port; no login or preferences UI is created.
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
  private final JButton saveMovieButton = new JButton("Save this movie");
  private final JTextArea description = textArea("description");
  private final JTextArea metadata = textArea("metadata");
  private final DefaultTableModel warnings =
      new DefaultTableModel(
          new String[] {"Trigger", "Start", "Safe Resume", "Severity", "Description"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
          return false;
        }
      };
  private final JTable reports = new JTable(warnings);
  private final BiConsumer<String, String> descriptionViewer;
  private Runnable backAction = () -> {};
  private SavedMoviesController savedMoviesController;
  private SavedMoviesViewModel savedMoviesViewModel;

  /**
   * Constructs a reusable view; all API and presentation dependencies are supplied from outside.
   *
   * @param viewModel observable presentation state
   * @param input movie-details input port, normally MovieMetadataController
   */
  public MovieMetadataPanel(MovieMetadataViewModel viewModel, MovieDetailsInputBoundary input) {
    this(viewModel, input, null);
  }

  MovieMetadataPanel(
      MovieMetadataViewModel viewModel,
      MovieDetailsInputBoundary input,
      BiConsumer<String, String> descriptionViewer) {
    this.viewModel = Objects.requireNonNull(viewModel);
    this.input = Objects.requireNonNull(input);
    this.descriptionViewer =
        descriptionViewer == null ? this::showDescriptionDialog : descriptionViewer;
    setName("movieMetadataPanel");
    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    title.setName("movieTitle");
    title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
    poster.setName("moviePoster");
    poster.setPreferredSize(new Dimension(POSTER_WIDTH, POSTER_HEIGHT));
    status.setName("movieStatus");
    final JButton back = new JButton("Back to search");
    back.addActionListener(event -> backAction.run());
    final JPanel heading = new JPanel(new BorderLayout(GAP, GAP));
    heading.add(title, BorderLayout.CENTER);
    heading.add(back, BorderLayout.EAST);
    add(heading, BorderLayout.NORTH);
    final JPanel text = new JPanel();
    text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
    text.add(new JLabel("Description"));
    text.add(new JScrollPane(description));
    text.add(new JLabel("Details"));
    text.add(new JScrollPane(metadata));
    final JPanel summary = new JPanel(new BorderLayout(GAP, GAP));
    summary.add(poster, BorderLayout.WEST);
    summary.add(text, BorderLayout.CENTER);
    final JTable table = reports;
    table.setName("triggerReports");
    table.setFillsViewportHeight(true);
    table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
    table.setToolTipText("Double-Click A Description To Read The Full Report.");
    table.getColumnModel().getColumn(0).setPreferredWidth(240);
    table.getColumnModel().getColumn(4).setPreferredWidth(500);
    table.getColumnModel().getColumn(4).setMinWidth(200);
    table.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent event) {
            openReportDescription(event);
          }
        });
    table.getAccessibleContext().setAccessibleName("Reported trigger times and descriptions");
    final JPanel timeline = new JPanel(new BorderLayout());
    timeline.add(new JLabel("Community Trigger Reports"), BorderLayout.NORTH);
    timeline.add(new JScrollPane(table), BorderLayout.CENTER);
    final JSplitPane body = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summary, timeline);
    body.setResizeWeight(0.6);
    add(body, BorderLayout.CENTER);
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
    footer.add(new MovieApiAttribution(), BorderLayout.SOUTH);
    add(footer, BorderLayout.SOUTH);
    viewModel.addListener(this::refresh);
    refresh();
  }

  /** Loads a provider movie ID; safe to call from a Swing selection listener. */
  public void showMovie(String id) {
    final Runnable load =
        () -> {
          if (savedMoviesController != null) {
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

  /** Supplies navigation without coupling this panel to any particular parent frame. */
  public void setBackAction(Runnable action) {
    backAction = Objects.requireNonNull(action);
  }

  /** Connects optional account-specific saving while preserving this panel's standalone use. */
  public void setSavedMoviesController(
      SavedMoviesController controller, SavedMoviesViewModel model) {
    savedMoviesController = Objects.requireNonNull(controller);
    savedMoviesViewModel = Objects.requireNonNull(model);
    model.addListener(this::refreshSavedMovie);
    refreshSavedMovie();
  }

  private void changeSavedMovie() {
    if (!saveMovieButton.isEnabled() || savedMoviesController == null) {
      return;
    }
    final Movie movie = viewModel.getMovie();
    if (movie != null) {
      if (savedMoviesViewModel.isSaved()) {
        savedMoviesController.remove(movie.getId());
      } else {
        savedMoviesController.save(movie);
      }
    }
  }

  private void refreshSavedMovie() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refreshSavedMovie);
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

  private void refresh() {
    if (!SwingUtilities.isEventDispatchThread()) {
      SwingUtilities.invokeLater(this::refresh);
      return;
    }
    final Movie movie = viewModel.getMovie();
    title.setText(movie == null ? "Select a movie" : plainLabel(movie.getTitle()));
    description.setText(movie == null ? "" : movie.getOverview());
    metadata.setText(movie == null ? "" : metadataText(movie));
    description.setCaretPosition(0);
    metadata.setCaretPosition(0);
    warnings.setRowCount(0);
    PosterImages.load(
        poster, movie == null ? null : movie.getPosterUrl(), POSTER_WIDTH, POSTER_HEIGHT);
    if (movie != null) {
      for (MovieWarning warning : movie.getWarnings()) {
        warnings.addRow(
            new Object[] {
              warning.getTopicName(),
              time(warning.getStartMillis()),
              time(warning.getEndMillis()),
              warning.getSeverity() == null ? "-" : warning.getSeverity(),
              warning.getDescription()
            });
      }
    }
    fitReportColumns();
    if (viewModel.isLoading()) {
      status.setText("Loading movie information…");
    } else if (viewModel.getErrorMessage() != null) {
      status.setText(plainLabel(viewModel.getErrorMessage()));
    } else if (movie != null && "unavailable".equals(movie.getWarningFetchStatus())) {
      status.setText(
          plainLabel(
              "Movie loaded; trigger reports unavailable. " + movie.getWarningFetchMessage()));
    } else if (movie != null && "not_requested".equals(movie.getWarningFetchStatus())) {
      status.setText("Trigger reports have not been requested for this sample movie.");
    } else {
      status.setText(
          movie == null ? " " : movie.getWarnings().size() + " positive trigger reports.");
    }
    refreshSavedMovie();
  }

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
      detail(result, "Community Ratings", fields.get("numRatings"));
    }
    if (nonnegativeNumber(fields.get("numComments"))) {
      detail(result, "Community Comments", fields.get("numComments"));
    }
    return result.toString();
  }

  private static void detail(StringBuilder output, String label, Object value) {
    final String text = value == null ? "" : value.toString();
    output.append(label).append(": ").append(text.isBlank() ? "-" : text).append('\n');
  }

  private static boolean nonnegativeNumber(Object value) {
    return value instanceof Number
        && Double.isFinite(((Number) value).doubleValue())
        && ((Number) value).doubleValue() >= 0;
  }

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

  private void fitReportColumns() {
    final FontMetrics headers =
        reports.getTableHeader().getFontMetrics(reports.getTableHeader().getFont());
    final FontMetrics cells = reports.getFontMetrics(reports.getFont());
    for (int index = 1; index <= 3; index++) {
      final TableColumn column =
          reports.getColumnModel().getColumn(reports.convertColumnIndexToView(index));
      final int minimum = headers.stringWidth(warnings.getColumnName(index)) + 24;
      int width = minimum;
      for (int row = 0; row < warnings.getRowCount(); row++) {
        width = Math.max(width, cells.stringWidth(warnings.getValueAt(row, index).toString()) + 24);
      }
      column.setMaxWidth(Integer.MAX_VALUE);
      column.setMinWidth(minimum);
      column.setMaxWidth(width);
      column.setPreferredWidth(width);
      column.setWidth(width);
    }
  }

  private void openReportDescription(MouseEvent event) {
    if (event.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(event)) {
      return;
    }
    final int row = reports.rowAtPoint(event.getPoint());
    final int column = reports.columnAtPoint(event.getPoint());
    if (row >= 0 && column >= 0 && reports.convertColumnIndexToModel(column) == 4) {
      final int modelRow = reports.convertRowIndexToModel(row);
      descriptionViewer.accept(
          warnings.getValueAt(modelRow, 0).toString(), warnings.getValueAt(modelRow, 4).toString());
    }
  }

  private void showDescriptionDialog(String trigger, String text) {
    final JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            "Report Description: " + trigger,
            Dialog.ModalityType.DOCUMENT_MODAL);
    dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    final JPanel content = descriptionContent(text);
    final JButton close = new JButton("Close");
    close.addActionListener(event -> dialog.dispose());
    final JPanel actions = new JPanel();
    actions.add(new MovieApiAttribution());
    actions.add(close);
    content.add(actions, BorderLayout.SOUTH);
    dialog.setContentPane(content);
    dialog.getRootPane().setDefaultButton(close);
    dialog
        .getRootPane()
        .registerKeyboardAction(
            event -> dialog.dispose(),
            KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    dialog.setPreferredSize(new Dimension(680, 480));
    dialog.setMinimumSize(new Dimension(400, 250));
    dialog.pack();
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }

  static JPanel descriptionContent(String text) {
    final JPanel panel = new JPanel(new BorderLayout(GAP, GAP));
    panel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
    final JTextArea area = textArea("fullTriggerDescription");
    area.setText(text == null || text.isBlank() ? "No Description Available." : text);
    area.setCaretPosition(0);
    final JScrollPane scroll =
        new JScrollPane(
            area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    panel.add(scroll, BorderLayout.CENTER);
    return panel;
  }

  private static JTextArea textArea(String name) {
    final JTextArea area = new JTextArea(5, 40);
    area.setName(name);
    area.setEditable(false);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    return area;
  }

  private static String time(Long millis) {
    if (millis == null) {
      return "-";
    }
    final long seconds = millis / 1000;
    return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
  }

  private static String plainLabel(String value) {
    // JLabel interprets an API string starting with <html> as markup unless explicitly escaped.
    return "<html>"
        + value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        + "</html>";
  }
}
