package interface_adapter.movie_details;

import java.util.Objects;
import use_case.movie_details.MovieDetailsOutputBoundary;
import use_case.movie_details.MovieDetailsOutputData;

/** Adapts application output to observable movie presentation state. */
public final class MovieMetadataPresenter implements MovieDetailsOutputBoundary {
  private final MovieMetadataViewModel viewModel;

  /** Connects an output boundary to the supplied view model. */
  public MovieMetadataPresenter(MovieMetadataViewModel viewModel) {
    this.viewModel = Objects.requireNonNull(viewModel);
  }

  @Override
  public void prepareSuccessView(MovieDetailsOutputData output) {
    viewModel.showMovie(output.getMovie());
  }

  @Override
  public void prepareFailView(String message) {
    viewModel.showError(message);
  }
}
