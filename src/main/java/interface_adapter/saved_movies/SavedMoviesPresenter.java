package interface_adapter.saved_movies;

import interface_adapter.profile_overview.ProfileOverviewState;
import interface_adapter.profile_overview.ProfileOverviewViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.saved_movies.SavedMoviesOutputBoundary;
import use_case.saved_movies.SavedMoviesOutputData;
import use_case.search_movie.MovieResult;

/** Updates the selected movie and existing profile without changing navigation. */
public class SavedMoviesPresenter implements SavedMoviesOutputBoundary {
  private final SavedMoviesViewModel viewModel;
  private final ProfileOverviewViewModel profileViewModel;
  private final String username;

  /** Connects collection outcomes to the existing detail and profile view models. */
  public SavedMoviesPresenter(
      SavedMoviesViewModel viewModel, ProfileOverviewViewModel profileViewModel, String username) {
    this.viewModel = viewModel;
    this.profileViewModel = profileViewModel;
    this.username = username;
  }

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

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.showError(errorMessage);
    if (hasMatchingProfile(username)) {
      profileViewModel.getState().setErrorMessage(errorMessage);
      profileViewModel.notifyStateChanged();
    }
  }

  private boolean hasMatchingProfile(String account) {
    return account != null
        && profileViewModel != null
        && Objects.equals(account, profileViewModel.getState().getUsername());
  }
}
