package use_case.mainpage_overview;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.List;
import use_case.search_movie.MovieResult;

/** Loads the current account profile and forwards its contents or a failure to presentation. */
public class OverviewInteractor implements OverviewInputBoundary {

  public static final String LOAD_FAILED_MESSAGE =
      "Your profile could not be loaded. Please try again.";

  private final OverviewDataAccessInterface profileDataAccess;
  private final OverviewOutputBoundary presenter;

  /**
   * Connects profile loading to the existing persistence and presentation ports.
   *
   * @param profileDataAccess source of the current account and its profile contents
   * @param presenter receiver of profile results, loading errors, and navigation requests
   */
  public OverviewInteractor(
      OverviewDataAccessInterface profileDataAccess, OverviewOutputBoundary presenter) {

    this.profileDataAccess = profileDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute() {
    final String username = profileDataAccess.getCurrentUsername();

    if (username == null) {
      presenter.prepareNotLoggedInView();
      return;
    }

    try {
      final List<String> preferences = profileDataAccess.getTriggerPreferenceSummaries(username);
      final List<String> reviews = profileDataAccess.getReviews(username);
      final List<Movie> movies = profileDataAccess.getSavedMovies(username);

      final OverviewOutputData outputData =
          new OverviewOutputData(
              username,
              preferences,
              reviews,
              toResults(movies),
              profileDataAccess.getProfilePicturePath(username));

      presenter.prepareSuccessView(outputData);
    } catch (ProfileDataAccessException exception) {
      presenter.prepareFailView(LOAD_FAILED_MESSAGE);
    }
  }

  @Override
  public void switchToSearchView() {
    presenter.switchToSearchView();
  }

  private static List<MovieResult> toResults(List<Movie> movies) {

    final List<MovieResult> results = new ArrayList<>();

    for (Movie movie : movies) {
      results.add(
          new MovieResult(
              movie.getId(),
              movie.getTitle(),
              movie.getReleaseYear(),
              movie.getPosterUrl(),
              movie.getVoteAverage()));
    }

    return results;
  }
}
