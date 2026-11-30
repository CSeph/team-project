package interface_adapter.movie_details;

import java.util.Objects;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;

/**
 * Maps the application outcome to observable selected-movie state.
 *
 * <ul>
 *   <li>Input: The details output boundary supplies a movie response or a readable failure.
 *   <li>Action: Maps the application outcome to observable selected-movie state.
 *   <li>Output: The metadata view model notifies the panel to refresh its display.
 * </ul>
 *
 * <p>SOLID: SRP limits the presenter to presentation mapping.
 *
 * <p>Pattern: Adapter from the details output port to an Observer subject.
 */
public final class MovieMetadataPresenter implements MovieDetailsOutputBoundary {
  private final MovieMetadataViewModel viewModel;

  /**
   * Stores the presentation destination without depending on a Swing component.
   *
   * <ul>
   *   <li>Input: The composition root or asynchronous controller supplies the target view model.
   *   <li>Action: Stores the presentation destination without depending on a Swing component.
   *   <li>Output: The caller receives the output-boundary adapter used by its interactor.
   * </ul>
   *
   * <p>SOLID: SRP limits the presenter to presentation mapping.
   *
   * <p>Pattern: Adapter from the details output port to an Observer subject.
   *
   * @param viewModel observable presentation state supplied by composition
   */
  public MovieMetadataPresenter(MovieMetadataViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel);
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
   * <p>SOLID: SRP limits the presenter to presentation mapping.
   *
   * <p>Pattern: Adapter from the details output port to an Observer subject.
   *
   * @param output response DTO or output port supplied by the caller
   */
  @Override
  public void prepareSuccessView(MovieDetailsOutputData output) {
    viewModel.showMovie(output.getMovie());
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
   * <p>SOLID: SRP limits the presenter to presentation mapping.
   *
   * <p>Pattern: Adapter from the details output port to an Observer subject.
   *
   * @param message readable application failure message
   */
  @Override
  public void prepareFailView(String message) {
    viewModel.showError(message);
  }
}
