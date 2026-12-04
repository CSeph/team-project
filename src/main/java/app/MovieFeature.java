package app;

import interface_adapter.movie_details.MovieMetadataController;
import interface_adapter.movie_details.MovieMetadataViewModel;
import interface_adapter.navigation.ViewSwitcher;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import interface_adapter.saved_movies.SavedMoviesController;
import interface_adapter.saved_movies.SavedMoviesViewModel;
import interface_adapter.search_movie.SearchMovieController;
import interface_adapter.search_movie.SearchMovieViewModel;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import use_case.saved_movies.SavedMoviesDataAccessInterface;
import use_case.saved_movies.SavedMoviesInteractor;
import view.MovieMetadataPanel;
import view.ProfileOverviewView;
import view.SearchMovieView;

/**
 * Composes movie search and selected details independently of account/settings wiring.
 *
 * <ul>
 *   <li>Input: provider ports from MovieApiFactory and existing Swing views from AppBuilder.
 *   <li>Action: connects the two movie input boundaries to their existing presentation models.
 *   <li>Output: movie selections open the reusable details panel in the existing card container.
 * </ul>
 *
 * <p>SOLID: SRP isolates movie composition from teammates' account composition. Pattern: Facade
 * provides one installation operation for the movie feature.
 */
public final class MovieFeature {
  private final MovieApiFactory movies;

  /**
   * Selects the provider used by both movie outputs.
   *
   * <ul>
   *   <li>Input: configured live or injected test provider ports.
   *   <li>Action: retains the movie factory without opening any UI or making HTTP calls.
   *   <li>Output: the same provider supplies search, details, and JSON clients.
   * </ul>
   *
   * <p>SOLID: DIP keeps HTTP implementation choices at the composition root. Pattern: Facade.
   *
   * @param movies interchangeable movie-provider factory
   */
  public MovieFeature(MovieApiFactory movies) {
    this.movies = Objects.requireNonNull(movies);
  }

  /**
   * Connects existing movie controls without replacing any account/settings flow.
   *
   * <ul>
   *   <li>Input: application cards, search view/model, profile selection callback and navigation.
   *   <li>Action: composes asynchronous search/details and shares a movie-selection callback.
   *   <li>Output: results go to the search model; selected metadata goes to MovieMetadataPanel.
   * </ul>
   *
   * <p>SOLID: OCP extends the existing screens through their public callbacks. Pattern: Facade
   * composes the controllers' Decorator-based asynchronous input boundaries.
   *
   * @param cards existing application container
   * @param search existing search screen
   * @param searchModel existing search presentation state
   * @param profile existing profile screen, or null for a standalone search
   * @param navigation existing navigation boundary
   */
  public void install(
      JPanel cards,
      SearchMovieView search,
      SearchMovieViewModel searchModel,
      ProfileOverviewView profile,
      ViewSwitcher navigation) {
    install(cards, search, searchModel, profile, navigation, null, null);
  }

  /**
   * Adds account-specific saving through the existing movie and profile presentation models.
   *
   * <ul>
   *   <li>Input: existing views, navigation, and an optional shared saved-movie persistence port.
   *   <li>Action: installs search/details and connects one saved-movie use case to both screens.
   *   <li>Output: selections open details; successful writes refresh the saved button and cards.
   * </ul>
   *
   * <p>SOLID: DIP keeps persistence behind an application port. Pattern: Facade composes the movie
   * feature without changing teammates' account use cases.
   *
   * @param cards existing application container
   * @param search existing search screen
   * @param searchModel existing search presentation state
   * @param profile existing profile screen, or null for a standalone search
   * @param navigation existing navigation boundary
   * @param savedMovies shared collection port, or null to omit account saving
   * @param profileModel existing profile presentation state, or null without a profile
   * @return the installed movie details panel
   */
  public MovieMetadataPanel install(
      JPanel cards,
      SearchMovieView search,
      SearchMovieViewModel searchModel,
      ProfileOverviewView profile,
      ViewSwitcher navigation,
      SavedMoviesDataAccessInterface savedMovies,
      ProfileOverviewViewModel profileModel) {
    install(cards, search, searchModel, profile, navigation, savedMovies, profileModel, null);
  }

  /**
   * Shares movie composition between connected storage and pending collection actions.
   *
   * <ul>
   *   <li>Input: public installation methods supply the provider, views, and selected save mode.
   *   <li>Action: installs one metadata panel and the matching collection callbacks.
   *   <li>Output: movie retrieval stays available while saving follows the selected integration.
   * </ul>
   *
   * <p>SOLID: SRP centralizes movie wiring. Pattern: Facade delegates pending UI behavior through a
   * Strategy callback and connected operations through application boundaries.
   *
   * @param cards existing application container
   * @param search existing search screen
   * @param searchModel search presentation state
   * @param profile optional profile screen
   * @param navigation existing navigation boundary
   * @param savedMovies optional connected persistence port
   * @param profileModel optional profile presentation state
   * @param unavailableAction optional pending-action presentation callback
   */
  private void install(
      JPanel cards,
      SearchMovieView search,
      SearchMovieViewModel searchModel,
      ProfileOverviewView profile,
      ViewSwitcher navigation,
      SavedMoviesDataAccessInterface savedMovies,
      ProfileOverviewViewModel profileModel,
      Consumer<String> unavailableAction) {
    final SearchMovieController searches =
        new SearchMovieController(
            movies::search, searchModel, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
    search.setSearchMovieController(searches);
    search.setMovieRatingsAvailable(false);
    final MovieMetadataViewModel metadataModel = new MovieMetadataViewModel();
    final MovieMetadataController details =
        new MovieMetadataController(
            movies::details, metadataModel, ForkJoinPool.commonPool(), SwingUtilities::invokeLater);
    final MovieMetadataPanel panel = new MovieMetadataPanel(metadataModel, details);
    if (unavailableAction != null) {
      panel.setSavingUnavailableAction(() -> unavailableAction.accept("Saving movies"));
      if (profile != null) {
        profile.setMovieRemovedAction(id -> unavailableAction.accept("Removing saved movies"));
      }
    } else if (savedMovies != null) {
      final SavedMoviesViewModel savedModel = new SavedMoviesViewModel();
      final SavedMoviesController saved =
          new SavedMoviesController(
              output -> new SavedMoviesInteractor(savedMovies, output),
              savedModel,
              profileModel,
              savedMovies::getCurrentUsername,
              ForkJoinPool.commonPool(),
              SwingUtilities::invokeLater);
      panel.setSavedMoviesController(saved, savedModel);
      if (profile != null) {
        profile.setMovieRemovedAction(saved::remove);
      }
    }
    panel.setBackAction(() -> navigation.switchTo(SearchMovieViewModel.VIEW_NAME));
    cards.add(panel, MovieMetadataViewModel.VIEW_NAME);
    final Consumer<String> select =
        id -> {
          navigation.switchTo(MovieMetadataViewModel.VIEW_NAME);
          panel.showMovie(id);
        };
    search.setMovieSelectedAction(select);
    if (profile != null) {
      profile.setMovieSelectedAction(select);
    }
    searches.loadFilterOptions();
    return panel;
  }

  /**
   * Connects movie viewing while Save and Remove report that integration is pending.
   *
   * <ul>
   *   <li>Input: existing movie/profile views and the parent's not-connected dialog callback.
   *   <li>Action: installs metadata normally and routes collection edits only to that callback.
   *   <li>Output: Save and profile Remove show an informational message without storage requests.
   * </ul>
   *
   * <p>SOLID: OCP selects pending behavior through a callback. Pattern: Facade composes the views
   * without modifying account authentication or the ready persistence implementations.
   *
   * @param cards existing application container
   * @param search existing search screen
   * @param searchModel existing search presentation state
   * @param profile existing profile screen, or null without a profile
   * @param navigation existing navigation boundary
   * @param unavailableAction parent-owned informational dialog receiving the pending action name
   */
  public void installPendingSavedMovies(
      JPanel cards,
      SearchMovieView search,
      SearchMovieViewModel searchModel,
      ProfileOverviewView profile,
      ViewSwitcher navigation,
      Consumer<String> unavailableAction) {
    install(
        cards,
        search,
        searchModel,
        profile,
        navigation,
        null,
        null,
        Objects.requireNonNull(unavailableAction));
  }
}
