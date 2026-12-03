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

/**
 * Presents the existing movie-search controls and results through injected collaborators.
 *
 * <ul>
 *   <li>Input: Swing controls supply user requests, and the presenter publishes search state.
 *   <li>Action: observes state and delegates search, profile, upload, and movie-selection actions.
 *   <li>Output: result cards and messages appear in a reusable Swing panel.
 * </ul>
 *
 * <p>SOLID — SRP: search presentation is separated from provider access and account behavior.
 * Pattern — Observer and Composite: state changes render a tree of existing Swing controls.
 */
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
  private final JLabel sourceLabel = new JLabel();
  private final JPanel resultsGrid = new JPanel(new GridLayout(0, GRID_COLUMNS, GAP, GAP));

  private SearchMovieController searchMovieController;
  private ProfileOverviewController profileOverviewController;
  private Consumer<String> movieSelectedAction = movieId -> {};
  private Runnable uploadAction = () -> {};
  private List<String> shownGenres = new ArrayList<>();
  private boolean updatingFilters;

  /**
   * Builds the existing movie-search page around observable presentation state.
   *
   * <ul>
   *   <li>Input: the application supplies the search view model.
   *   <li>Action: registers an observer and assembles search, filter, navigation, and result
   *       controls.
   *   <li>Output: the panel can be registered with the application's existing view manager.
   * </ul>
   *
   * <p>SOLID — SRP: the view presents search state while controllers perform operations. Pattern —
   * Observer and Composite: model notifications update grouped Swing components.
   *
   * @param viewModel state published by the movie-search presenter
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
    add(sourceLabel, BorderLayout.SOUTH);

    fillStaticFilterOptions();
    wireActions();
    showMessage("Type a movie title and press Search.", false);
  }

  /**
   * Assembles the title-search and existing navigation controls.
   *
   * <ul>
   *   <li>Input: the view constructor supplies its preconfigured buttons and search field.
   *   <li>Action: groups title entry, search, profile, and upload actions in a toolbar.
   *   <li>Output: the toolbar becomes the upper child of the search view.
   * </ul>
   *
   * <p>SOLID — SRP: toolbar layout is separate from search execution. Pattern — Composite: several
   * controls are exposed as one toolbar panel.
   *
   * @return search and navigation toolbar
   */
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

  /**
   * Assembles the existing genre, year, and rating controls.
   *
   * <ul>
   *   <li>Input: the view constructor supplies its filter widgets.
   *   <li>Action: groups filter controls with labels and the reset action.
   *   <li>Output: the filter toolbar is embedded above the movie results.
   * </ul>
   *
   * <p>SOLID — SRP: filter layout does not perform filtering. Pattern — Composite: filter controls
   * form one toolbar child.
   *
   * @return filter toolbar panel
   */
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

  /**
   * Creates an accessible label for a filter choice.
   *
   * <ul>
   *   <li>Input: the filter toolbar supplies label text and its associated combo box.
   *   <li>Action: links the label to the control using Swing's label relationship.
   *   <li>Output: the label is returned to the filter toolbar.
   * </ul>
   *
   * <p>SOLID — SRP: label association is centralized in one helper. Pattern — Composite role:
   * creates a labeled leaf for the filter toolbar.
   *
   * @param text label supplied by the filter toolbar
   * @param box filter control described by the label
   * @return accessible label for the supplied control
   */
  private static JLabel labelFor(String text, JComboBox<String> box) {
    final JLabel label = new JLabel(text);
    label.setLabelFor(box);
    return label;
  }

  /**
   * Populates the fixed year and minimum-rating choices.
   *
   * <ul>
   *   <li>Input: the constructor supplies the configured year range and rating steps.
   *   <li>Action: adds the Any choice and supported static filter values.
   *   <li>Output: year and rating combo boxes expose those choices to the user.
   * </ul>
   *
   * <p>SOLID — SRP: static choice initialization is separate from dynamic genre retrieval. Pattern
   * — Composite role: configures filter-control leaves.
   */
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

  /**
   * Connects Swing events to the existing controller and callback entry points.
   *
   * <ul>
   *   <li>Input: the constructor supplies search, filter, profile, and upload controls.
   *   <li>Action: registers action listeners and coordinates filter resets.
   *   <li>Output: user actions reach search operations, profile loading, or the parent upload
   *       callback.
   * </ul>
   *
   * <p>SOLID — DIP: the view delegates operations instead of retrieving provider data itself.
   * Pattern — Observer: Swing action listeners receive control events.
   */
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

  /**
   * Refreshes results after a meaningful filter change.
   *
   * <ul>
   *   <li>Input: a filter listener supplies the current field and update state.
   *   <li>Action: starts a search only when text exists and the filters are not being reset.
   *   <li>Output: the request goes through the configured search controller.
   * </ul>
   *
   * <p>SOLID — SRP: this helper only decides whether to resubmit the current query. Pattern —
   * Observer role: handles changes emitted by filter controls.
   */
  private void rerunIfSearched() {
    if (!updatingFilters && !searchField.getText().isBlank()) {
      runSearch();
    }
  }

  /**
   * Converts the current controls into a controller request.
   *
   * <ul>
   *   <li>Input: search or filter listeners provide the current title and selected options.
   *   <li>Action: calls the configured controller when one has been installed.
   *   <li>Output: the controller receives the title, genres, year, and minimum rating.
   * </ul>
   *
   * <p>SOLID — DIP: provider access remains behind the controller's application input boundary.
   * Pattern — Observer role: delegates user events to the application operation.
   */
  private void runSearch() {
    if (searchMovieController == null) {
      return;
    }
    searchMovieController.execute(
        searchField.getText(), selectedGenres(), selectedYear(), selectedMinRating());
  }

  /**
   * Reads the checked dynamic genre controls.
   *
   * <ul>
   *   <li>Input: the current genre checkboxes supply their selection state.
   *   <li>Action: collects the labels of checked genre options.
   *   <li>Output: the returned list goes to the search controller as filter input.
   * </ul>
   *
   * <p>SOLID — SRP: reading genre selections is separate from applying filter strategies. Pattern —
   * Observer role: supplies current control state when an event occurs.
   *
   * @return the currently checked genre names
   */
  private List<String> selectedGenres() {
    final List<String> genres = new ArrayList<>();
    for (JCheckBox check : genreChecks) {
      if (check.isSelected()) {
        genres.add(check.getText());
      }
    }
    return genres;
  }

  /**
   * Refreshes the genre selector summary.
   *
   * <ul>
   *   <li>Input: selected genre controls provide their current labels.
   *   <li>Action: formats a count and a descriptive tooltip.
   *   <li>Output: the genre button shows the current selection summary.
   * </ul>
   *
   * <p>SOLID — SRP: summary rendering does not change genre selection. Pattern — Observer role:
   * reflects checkbox changes in a related control.
   */
  private void updateGenreButtonText() {
    final List<String> genres = selectedGenres();
    if (genres.isEmpty()) {
      genreButton.setText("Genres: Any ▾");
    } else {
      genreButton.setText("Genres (" + genres.size() + ") ▾");
    }
    genreButton.setToolTipText(genres.isEmpty() ? null : String.join(", ", genres));
  }

  /**
   * Reads the selected release-year filter.
   *
   * <ul>
   *   <li>Input: the release-year combo box provides its current value.
   *   <li>Action: maps Any or no selection to an omitted filter.
   *   <li>Output: the returned year is passed to the search controller.
   * </ul>
   *
   * <p>SOLID — SRP: this helper only converts a year control value. Pattern — Observer role:
   * supplies current state for a search event.
   *
   * @return selected year, or null when no year filter is requested
   */
  private Integer selectedYear() {
    final Object choice = yearBox.getSelectedItem();
    if (choice == null || ANY.equals(choice)) {
      return null;
    }
    return Integer.valueOf(choice.toString());
  }

  /**
   * Reads the selected minimum-rating filter.
   *
   * <ul>
   *   <li>Input: the minimum-rating combo box supplies its current value.
   *   <li>Action: maps Any to an omitted filter and parses a numeric threshold.
   *   <li>Output: the threshold is passed to the search controller.
   * </ul>
   *
   * <p>SOLID — SRP: this helper only converts a rating control value. Pattern — Observer role:
   * supplies current state for a search event.
   *
   * @return selected rating threshold, or null to omit this filter
   */
  private Double selectedMinRating() {
    final Object choice = ratingBox.getSelectedItem();
    if (choice == null || ANY.equals(choice)) {
      return null;
    }
    return Double.valueOf(choice.toString().replace("+", ""));
  }

  /**
   * Renders the latest successful search or failure notification.
   *
   * <ul>
   *   <li>Input: the search view model notifies its registered observer.
   *   <li>Action: refreshes genre choices, result cards, and status text.
   *   <li>Output: the existing results grid and message label show the new state.
   * </ul>
   *
   * <p>SOLID — SRP: presentation changes remain separate from search retrieval. Pattern — Observer:
   * this method is the view model notification handler.
   */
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

  /**
   * Rebuilds dynamic genre choices while retaining matching selections.
   *
   * <ul>
   *   <li>Input: the presenter supplies available genre names through the view model.
   *   <li>Action: replaces changed menu choices and connects their selection listeners.
   *   <li>Output: the genre menu exposes choices for future search requests.
   * </ul>
   *
   * <p>SOLID — OCP: provider genre changes require no fixed list edits in this view. Pattern —
   * Observer role: adapts new presentation state into filter controls.
   *
   * @param genres available genre labels supplied by the search state
   */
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

  /**
   * Displays one search status or failure message.
   *
   * <ul>
   *   <li>Input: initialization or the state observer supplies message text and severity.
   *   <li>Action: updates the label text and chooses its presentation color.
   *   <li>Output: the message label communicates the search outcome to the user.
   * </ul>
   *
   * <p>SOLID — SRP: status presentation is isolated from result retrieval. Pattern — Observer role:
   * renders messages emitted by presentation state.
   *
   * @param message display text supplied by initialization or the presenter
   * @param isError whether the message represents a failure
   */
  private void showMessage(String message, boolean isError) {
    messageLabel.setText(message);
    messageLabel.setForeground(isError ? ERROR_COLOR : Color.DARK_GRAY);
  }

  /**
   * Exposes the search view identifier used by existing navigation.
   *
   * <ul>
   *   <li>Input: the view manager or composition root requests this panel's registered name.
   *   <li>Action: returns the view model's stable search-view identifier.
   *   <li>Output: the caller uses the identifier to select this card.
   * </ul>
   *
   * <p>SOLID — SRP: this accessor exposes navigation identity without navigating. Pattern —
   * Composite role: identifies this top-level Swing component.
   *
   * @return the search view identifier
   */
  public String getViewName() {
    return SearchMovieViewModel.VIEW_NAME;
  }

  /**
   * Installs the controller used for search and filter requests.
   *
   * <ul>
   *   <li>Input: the application composition root supplies a configured search controller.
   *   <li>Action: stores the collaborator used by existing action listeners.
   *   <li>Output: future search events reach that controller.
   * </ul>
   *
   * <p>SOLID — DIP: retrieval details are supplied by composition instead of created by the view.
   * Pattern — Observer role: connects user-event listeners to their request destination.
   *
   * @param controller controller configured by the application builder
   */
  public void setSearchMovieController(SearchMovieController controller) {
    this.searchMovieController = controller;
  }

  /**
   * Clears the previous account's search without triggering another provider request.
   *
   * <ul>
   *   <li>Input: movie composition observes a changed account on the Swing event thread.
   *   <li>Action: cancels stale work, clears controls and state, and restores the initial prompt.
   *   <li>Output: the next account receives an empty search field and results grid.
   * </ul>
   *
   * <p>SOLID: SRP confines this operation to search presentation. Pattern: Observer responds to
   * session changes while the controller's Decorator invalidates previous callbacks.
   */
  public void resetSearch() {
    if (searchMovieController != null) {
      searchMovieController.cancelPendingSearch();
    }
    updatingFilters = true;
    try {
      searchField.setText("");
      for (JCheckBox check : genreChecks) {
        check.setSelected(false);
      }
      yearBox.setSelectedItem(ANY);
      ratingBox.setSelectedItem(ANY);
      updateGenreButtonText();
      viewModel.setState(new SearchMovieState());
      viewModel.notifyStateChanged();
      showMessage("Type a movie title and press Search.", false);
    } finally {
      updatingFilters = false;
    }
  }

  /**
   * Installs the existing account-profile navigation controller.
   *
   * <ul>
   *   <li>Input: the application builder supplies the profile controller.
   *   <li>Action: stores the collaborator invoked by the My Profile action.
   *   <li>Output: profile-button events reach the existing account-profile flow.
   * </ul>
   *
   * <p>SOLID — SRP: profile behavior is delegated to its existing owner. Pattern — Observer role:
   * connects the profile-button listener to its destination.
   *
   * @param controller existing account-profile controller
   */
  public void setProfileOverviewController(ProfileOverviewController controller) {
    this.profileOverviewController = controller;
  }

  /**
   * Supplies navigation for a selected search result.
   *
   * <ul>
   *   <li>Input: the embedding application provides a provider-ID callback.
   *   <li>Action: stores the action given to subsequently rendered result cards.
   *   <li>Output: View details selections reach the parent-owned navigation callback.
   * </ul>
   *
   * <p>SOLID — OCP: different applications can choose their own details destination. Pattern —
   * Composite role: parent navigation is passed to movie-card children.
   *
   * @param action callback accepting the selected provider movie ID
   */
  public void setMovieSelectedAction(Consumer<String> action) {
    this.movieSelectedAction = action;
  }

  /**
   * Supplies the existing upload navigation callback.
   *
   * <ul>
   *   <li>Input: the application builder provides the teammate-owned upload action.
   *   <li>Action: stores the action invoked by the Upload Media button.
   *   <li>Output: upload clicks reach the parent application's callback.
   * </ul>
   *
   * <p>SOLID — SRP: upload implementation remains outside the movie-search view. Pattern — Observer
   * role: the upload-button listener invokes the supplied callback.
   *
   * @param action parent-owned upload navigation callback
   */
  public void setUploadAction(Runnable action) {
    this.uploadAction = action;
  }

  /**
   * Supplies optional descriptive text for an embedding application.
   *
   * <ul>
   *   <li>Input: a demo or parent view provides a descriptive label.
   *   <li>Action: updates the optional footer label.
   *   <li>Output: the footer displays the supplied text without changing the search operation.
   * </ul>
   *
   * <p>SOLID — OCP: embedding descriptions can change without modifying the search controls.
   * Pattern — Composite role: configures an optional label child.
   *
   * @param label description supplied by the embedding application
   */
  public void setDataSourceLabel(String label) {
    sourceLabel.setText(label);
  }

  /**
   * Controls unrelated account and upload actions for embedded demonstrations.
   *
   * <ul>
   *   <li>Input: the parent application indicates whether account and upload navigation are
   *       available.
   *   <li>Action: enables or disables those existing buttons together.
   *   <li>Output: the panel exposes only navigation supported by its embedding parent.
   * </ul>
   *
   * <p>SOLID — OCP: the same search view can serve the application and a standalone demo. Pattern —
   * Composite role: configures navigation-control children.
   *
   * @param enabled whether account and upload navigation are available
   */
  public void setAuxiliaryActionsEnabled(boolean enabled) {
    profileButton.setEnabled(enabled);
    uploadButton.setEnabled(enabled);
  }

  /**
   * Configures rating filtering according to the movie provider's capabilities.
   *
   * <ul>
   *   <li>Input: the composition root supplies whether movie-review scores are available.
   *   <li>Action: disables an unsupported rating control and clears its selection.
   *   <li>Output: search requests avoid an unavailable provider-specific filter.
   * </ul>
   *
   * <p>SOLID — LSP: the view remains usable with providers that omit optional review scores.
   * Pattern — Strategy role: exposes only rating-filter input supported by the provider.
   *
   * @param available whether returned movies include review scores
   */
  public void setMovieRatingsAvailable(boolean available) {
    ratingBox.setEnabled(available);
    ratingBox.setToolTipText(
        available ? null : "DoesTheDogDie provides trigger reports, not movie review scores.");
    if (!available) {
      ratingBox.setSelectedItem(ANY);
    }
  }
}
