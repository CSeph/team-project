package interface_adapter.search_movie;

import java.util.ArrayList;
import java.util.List;
import use_case.search_movie.SearchMovieOutputBoundary;
import use_case.search_movie.SearchMovieOutputData;

/**
 * Translates those outcomes into the existing observable search state.
 *
 * <ul>
 *   <li>Input: The search output boundary supplies search results, filter choices, or an error.
 *   <li>Action: Translates those outcomes into the existing observable search state.
 *   <li>Output: The view model notifies the search view to refresh its display.
 * </ul>
 *
 * <p>SOLID: SRP keeps presentation mapping separate from search rules.
 *
 * <p>Pattern: Adapter from the output port to an Observer subject.
 */
public class SearchMoviePresenter implements SearchMovieOutputBoundary {

  private final SearchMovieViewModel viewModel;

  /**
   * Stores the presentation destination without depending on a Swing component.
   *
   * <ul>
   *   <li>Input: The composition root or asynchronous controller supplies the target view model.
   *   <li>Action: Stores the presentation destination without depending on a Swing component.
   *   <li>Output: The caller receives the output-boundary adapter used by its interactor.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation mapping separate from search rules.
   *
   * <p>Pattern: Adapter from the output port to an Observer subject.
   *
   * @param viewModel observable presentation state supplied by composition
   */
  public SearchMoviePresenter(SearchMovieViewModel viewModel) {
    this.viewModel = viewModel;
  }

  /**
   * Copies the outcome into the existing view-model state and clears any previous error.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a successful movie response DTO.
   *   <li>Action: Copies the outcome into the existing view-model state and clears any previous
   *       error.
   *   <li>Output: Registered views are notified and render the successful result.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation mapping separate from search rules.
   *
   * <p>Pattern: Adapter from the output port to an Observer subject.
   *
   * @param outputData search result DTO supplied by the interactor
   */
  @Override
  public void prepareSuccessView(SearchMovieOutputData outputData) {
    final SearchMovieState state = viewModel.getState();
    state.setQuery(outputData.getQuery());
    state.setResults(outputData.getResults());
    state.setErrorMessage(null);
    viewModel.notifyStateChanged();
  }

  /**
   * Clears stale movie results and stores the failure for display.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a readable failure message.
   *   <li>Action: Clears stale movie results and stores the failure for display.
   *   <li>Output: Registered views are notified and render the error state.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation mapping separate from search rules.
   *
   * <p>Pattern: Adapter from the output port to an Observer subject.
   *
   * @param errorMessage readable failure supplied by the presenter or interactor
   */
  @Override
  public void prepareFailView(String errorMessage) {
    final SearchMovieState state = viewModel.getState();
    state.setResults(new ArrayList<>());
    state.setErrorMessage(errorMessage);
    viewModel.notifyStateChanged();
  }

  /**
   * Copies these choices into the current search presentation state.
   *
   * <ul>
   *   <li>Input: The search interactor supplies the sorted available genre names.
   *   <li>Action: Copies these choices into the current search presentation state.
   *   <li>Output: View-model listeners refresh the genre controls.
   * </ul>
   *
   * <p>SOLID: SRP keeps presentation mapping separate from search rules.
   *
   * <p>Pattern: Adapter from the output port to an Observer subject.
   *
   * @param genres genre labels from the provider or selected search controls
   */
  @Override
  public void prepareFilterOptionsView(List<String> genres) {
    viewModel.getState().setAvailableGenres(genres);
    viewModel.notifyStateChanged();
  }
}
