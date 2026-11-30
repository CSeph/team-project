package view;

import interface_adapter.profile_overview.ProfileOverviewController;
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMovieState;
import interface_adapter.search_movie.SearchMovieViewModel;
import interface_adapter.search_movie.SearchMovieViewModelListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import use_case.search_movie.MovieResult;

/** Displays the existing movie-search controls and results using an injected controller. */
public class SearchMovieView extends JPanel implements SearchMovieViewModelListener {

  static final String ANY = "Any";

  private static final int NEWEST_YEAR = 2026;
  private static final int OLDEST_YEAR = 1950;
  private static final int[] RATING_STEPS = {5, 6, 7, 8, 9};
  private static final int GRID_COLUMNS = 4;
  private static final int GAP = 10;
  private static final int SEARCH_COLUMNS = 24;
  private static final Color ERROR_COLOR = new Color(177, 28, 28);

  private final SearchMovieViewModel viewModel;

  private final JTextField searchField = new JTextField(SEARCH_COLUMNS);
  private final JButton searchButton = new JButton("Search");
  private final JButton profileButton = new JButton("My Profile");
  private final JButton uploadButton = new JButton("+ Upload Media");
  private final JButton genreButton = new JButton("Genres: Any ▾");
  private final JPopupMenu genreMenu = new JPopupMenu();
  private final List<JCheckBox> genreChecks = new ArrayList<>();
  private final JComboBox<String> yearBox = new JComboBox<>();
  private final JComboBox<String> ratingBox = new JComboBox<>();
  private final JButton clearFiltersButton = new JButton("Clear filters");
  private final JLabel messageLabel = new JLabel(" ");
  private final JLabel sourceLabel = new JLabel("Movie data");
  private final JPanel resultsGrid = new JPanel(new GridLayout(0, GRID_COLUMNS, GAP, GAP));

  private SearchMovieController searchMovieController;
  private ProfileOverviewController profileOverviewController;
  private Consumer<String> movieSelectedAction = movieId -> {};
  private Runnable uploadAction = () -> {};
  private List<String> shownGenres = new ArrayList<>();
  private boolean updatingFilters;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param viewModel display state updated by this presenter
   */
  public SearchMovieView(SearchMovieViewModel viewModel) {
    this.viewModel = viewModel;
    this.viewModel.addListener(this);
    searchField.setName("movieSearchQuery");
    searchButton.setName("movieSearchButton");
    resultsGrid.setName("movieSearchResults");

    setLayout(new BorderLayout(GAP, GAP));
    setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));

    final JPanel north = new JPanel(new GridLayout(0, 1, 0, 4));
    north.add(buildSearchBar());
    north.add(buildFilterBar());
    north.add(messageLabel);
    add(north, BorderLayout.NORTH);

    final JPanel gridHolder = new JPanel(new BorderLayout());
    gridHolder.add(resultsGrid, BorderLayout.NORTH);
    add(new JScrollPane(gridHolder), BorderLayout.CENTER);
    final JPanel source = new JPanel(new BorderLayout());
    source.add(sourceLabel, BorderLayout.CENTER);
    source.add(new MovieApiAttribution(), BorderLayout.EAST);
    add(source, BorderLayout.SOUTH);

    fillStaticFilterOptions();
    wireActions();
    showMessage("Type a movie title and press Search.", false);
  }

  private JPanel buildSearchBar() {
    final JPanel bar = new JPanel(new BorderLayout(GAP, 0));
    final JLabel title = new JLabel("Trigger Warning");
    title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

    final JPanel middle = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    final JLabel searchLabel = new JLabel("Search movie:");
    searchLabel.setLabelFor(searchField);
    middle.add(searchLabel);
    middle.add(searchField);
    middle.add(searchButton);

    final JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    right.add(uploadButton);
    right.add(profileButton);

    bar.add(title, BorderLayout.WEST);
    bar.add(middle, BorderLayout.CENTER);
    bar.add(right, BorderLayout.EAST);
    return bar;
  }

  private JPanel buildFilterBar() {
    final JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    bar.add(genreButton);
    bar.add(labelFor("Year:", yearBox));
    bar.add(yearBox);
    bar.add(labelFor("Min rating:", ratingBox));
    bar.add(ratingBox);
    bar.add(clearFiltersButton);
    return bar;
  }

  private static JLabel labelFor(String text, JComboBox<String> box) {
    final JLabel label = new JLabel(text);
    label.setLabelFor(box);
    return label;
  }

  private void fillStaticFilterOptions() {
    yearBox.addItem(ANY);
    for (int year = NEWEST_YEAR; year >= OLDEST_YEAR; year--) {
      yearBox.addItem(String.valueOf(year));
    }
    ratingBox.addItem(ANY);
    for (int step : RATING_STEPS) {
      ratingBox.addItem(step + "+");
    }
  }

  private void wireActions() {
    searchButton.addActionListener(event -> runSearch());
    searchField.addActionListener(event -> runSearch());
    genreButton.addActionListener(event -> genreMenu.show(genreButton, 0, genreButton.getHeight()));
    yearBox.addActionListener(event -> rerunIfSearched());
    ratingBox.addActionListener(event -> rerunIfSearched());
    clearFiltersButton.addActionListener(
        event -> {
          updatingFilters = true;
          for (JCheckBox check : genreChecks) {
            check.setSelected(false);
          }
          updateGenreButtonText();
          yearBox.setSelectedItem(ANY);
          ratingBox.setSelectedItem(ANY);
          updatingFilters = false;
          rerunIfSearched();
        });
    profileButton.addActionListener(
        event -> {
          if (profileOverviewController != null) {
            profileOverviewController.execute();
          }
        });
    uploadButton.addActionListener(event -> uploadAction.run());
  }

  private void rerunIfSearched() {
    if (!updatingFilters && !searchField.getText().isBlank()) {
      runSearch();
    }
  }

  private void runSearch() {
    if (searchMovieController == null) {
      return;
    }
    searchMovieController.execute(
        searchField.getText(), selectedGenres(), selectedYear(), selectedMinRating());
  }

  private List<String> selectedGenres() {
    final List<String> genres = new ArrayList<>();
    for (JCheckBox check : genreChecks) {
      if (check.isSelected()) {
        genres.add(check.getText());
      }
    }
    return genres;
  }

  private void updateGenreButtonText() {
    final List<String> genres = selectedGenres();
    if (genres.isEmpty()) {
      genreButton.setText("Genres: Any ▾");
    } else {
      genreButton.setText("Genres (" + genres.size() + ") ▾");
    }
    genreButton.setToolTipText(genres.isEmpty() ? null : String.join(", ", genres));
  }

  private Integer selectedYear() {
    final Object choice = yearBox.getSelectedItem();
    if (choice == null || ANY.equals(choice)) {
      return null;
    }
    return Integer.valueOf(choice.toString());
  }

  private Double selectedMinRating() {
    final Object choice = ratingBox.getSelectedItem();
    if (choice == null || ANY.equals(choice)) {
      return null;
    }
    return Double.valueOf(choice.toString().replace("+", ""));
  }

  @Override
  public void stateChanged() {
    final SearchMovieState state = viewModel.getState();
    refreshGenreOptions(state.getAvailableGenres());

    resultsGrid.removeAll();
    for (MovieResult movie : state.getResults()) {
      resultsGrid.add(new MovieCardPanel(movie, movieSelectedAction));
    }
    if (state.getErrorMessage() != null) {
      showMessage(state.getErrorMessage(), true);
    } else if (!state.getResults().isEmpty()) {
      showMessage(
          state.getResults().size() + " movie(s) found for \"" + state.getQuery() + "\".", false);
    }
    resultsGrid.revalidate();
    resultsGrid.repaint();
  }

  private void refreshGenreOptions(List<String> genres) {
    if (genres.equals(shownGenres)) {
      return;
    }
    final List<String> stillSelected = selectedGenres();
    genreMenu.removeAll();
    genreChecks.clear();
    for (String genre : genres) {
      final JCheckBox check = new JCheckBox(genre, stillSelected.contains(genre));
      check.addActionListener(
          event -> {
            updateGenreButtonText();
            rerunIfSearched();
          });
      genreChecks.add(check);
      genreMenu.add(check);
    }
    shownGenres = new ArrayList<>(genres);
    updateGenreButtonText();
  }

  private void showMessage(String message, boolean isError) {
    messageLabel.setText(message);
    messageLabel.setForeground(isError ? ERROR_COLOR : Color.DARK_GRAY);
  }

  public String getViewName() {
    return SearchMovieViewModel.VIEW_NAME;
  }

  public void setSearchMovieController(SearchMovieController controller) {
    this.searchMovieController = controller;
  }

  public void setProfileOverviewController(ProfileOverviewController controller) {
    this.profileOverviewController = controller;
  }

  public void setMovieSelectedAction(Consumer<String> action) {
    this.movieSelectedAction = action;
  }

  public void setUploadAction(Runnable action) {
    this.uploadAction = action;
  }

  /** Labels live versus sample data explicitly for applications embedding the search view. */
  public void setDataSourceLabel(String label) {
    sourceLabel.setText(label);
  }

  /** Allows a standalone metadata demo to disable unrelated account/upload navigation. */
  public void setAuxiliaryActionsEnabled(boolean enabled) {
    profileButton.setEnabled(enabled);
    uploadButton.setEnabled(enabled);
  }

  /** Disables review-score filtering for providers that do not supply a movie review score. */
  public void setMovieRatingsAvailable(boolean available) {
    ratingBox.setEnabled(available);
    ratingBox.setToolTipText(
        available ? null : "DoesTheDogDie provides trigger reports, not movie review scores.");
    if (!available) {
      ratingBox.setSelectedItem(ANY);
    }
  }
}
