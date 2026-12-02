package interface_adapter.saved_movies;

import interface_adapter.profile_overview.ProfileOverviewState;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.saved_movies.SavedMoviesOutputBoundary;
import use_case.saved_movies.SavedMoviesOutputData;
import use_case.search_movie.MovieResult;

/**
 * Updates the selected movie and the matching existing profile without changing navigation.
 *
 * <ul>
 *   <li>Input: the saved-movie use case supplies an outcome through its output boundary.
 *   <li>Action: converts saved entities to existing profile card DTOs and selected-movie state.
 *   <li>Output: the selected view model and the same account's profile observers receive updates.
 * </ul>
 *
 * <p>SOLID: DIP implements an application-owned output boundary without knowing CSV mechanics.
 * Pattern: Adapter translates application output into the existing presentation models.
 */
public class SavedMoviesPresenter implements SavedMoviesOutputBoundary {
  private final SavedMoviesViewModel viewModel;
  private final ProfileOverviewViewModel profileViewModel;
  private final String username;

  /**
   * Connects saved-movie outcomes to existing presentation models for one submitted account.
   *
   * <ul>
   *   <li>Input: the controller supplies selected state, an optional profile, and request username.
   *   <li>Action: retains these presentation destinations without registering navigation callbacks.
   *   <li>Output: later output-boundary callbacks update only the matching account's profile.
   * </ul>
   *
   * <p>SOLID: SRP limits this presenter to outcome translation. Pattern: Adapter.
   *
   * @param viewModel selected-movie saved-state destination
   * @param profileViewModel existing profile destination, or null for a standalone panel
   * @param username account identity captured by the controller when the request was submitted
   */
  public SavedMoviesPresenter(
      SavedMoviesViewModel viewModel, ProfileOverviewViewModel profileViewModel, String username) {
    this.viewModel = viewModel;
    this.profileViewModel = profileViewModel;
    this.username = username;
  }

  /**
   * Presents confirmed membership and replaces the matching profile's saved-movie cards.
   *
   * <ul>
   *   <li>Input: the application output boundary supplies a successful collection snapshot.
   *   <li>Action: updates membership and maps each immutable movie to the existing MovieResult DTO.
   *   <li>Output: matching profile observers and selected-movie observers refresh their controls.
   * </ul>
   *
   * <p>SOLID: OCP extends profile contents through its existing model API. Pattern: Adapter.
   *
   * @param data successful saved collection supplied by the application use case
   */
  @Override
  public void prepareSuccessView(SavedMoviesOutputData data) {
    viewModel.showSavedMovie(data);
    if (hasMatchingProfile(data.getUsername())) {
      final List<MovieResult> movies = new ArrayList<>();
      data.getSavedMovies().forEach(movie -> movies.add(new MovieResult(movie)));
      final ProfileOverviewState state = profileViewModel.getState();
      state.setSavedMovies(movies);
      state.setErrorMessage(null);
      profileViewModel.notifyStateChanged();
    }
  }

  /**
   * Presents a failure without replacing a previously confirmed collection.
   *
   * <ul>
   *   <li>Input: the application output boundary supplies an actionable failure explanation.
   *   <li>Action: records the error in selected state and, for the same account, profile state.
   *   <li>Output: the existing views display the failure without changing navigation.
   * </ul>
   *
   * <p>SOLID: SRP separates presentation from recovery or persistence. Pattern: Adapter.
   *
   * @param errorMessage failure explanation supplied by the application operation
   */
  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.showError(errorMessage);
    if (hasMatchingProfile(username)) {
      profileViewModel.getState().setErrorMessage(errorMessage);
      profileViewModel.notifyStateChanged();
    }
  }

  /**
   * Checks whether the optional profile currently displays the outcome's account.
   *
   * <ul>
   *   <li>Input: success uses the output username; failure uses the submitted username.
   *   <li>Action: excludes absent/guest identities and profiles showing a different account.
   *   <li>Output: the presenter uses the result to decide whether profile state may be updated.
   * </ul>
   *
   * <p>SOLID: SRP confines profile targeting to this presentation helper. Pattern: Adapter role.
   *
   * @param account account associated with the output being presented
   * @return whether the existing profile belongs to that nonblank account
   */
  private boolean hasMatchingProfile(String account) {
    return account != null
        && !account.isBlank()
        && profileViewModel != null
        && Objects.equals(account, profileViewModel.getState().getUsername());
  }
}
