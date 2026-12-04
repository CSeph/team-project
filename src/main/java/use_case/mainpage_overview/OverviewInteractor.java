package use_case.mainpage_overview;

import java.util.ArrayList;
import java.util.List;

import entity.movie.Movie;
import use_case.search_movie.MovieResult;

public class OverviewInteractor implements OverviewInputBoundary {

    public static final String LOAD_FAILED_MESSAGE =
            "Your profile could not be loaded. Please try again.";

    private final OverviewDataAccessInterface profileDataAccess;
    private final OverviewOutputBoundary presenter;

    public OverviewInteractor(
            OverviewDataAccessInterface profileDataAccess,
            OverviewOutputBoundary presenter) {

        this.profileDataAccess = profileDataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {

        final String username = profileDataAccess.getCurrentUsername();

        System.out.println("Profile username: " + username);

        if (username == null) {
            presenter.prepareNotLoggedInView();
            return;
        }

        try {
            System.out.println("Loading trigger preferences...");
            final List<String> preferences =
                    profileDataAccess.getTriggerPreferenceSummaries(username);
            System.out.println("Trigger preferences loaded.");

            System.out.println("Loading reviews...");
            final List<String> reviews =
                    profileDataAccess.getReviews(username);
            System.out.println("Reviews loaded.");

            System.out.println("Loading saved movies...");
            final List<Movie> movies =
                    profileDataAccess.getSavedMovies(username);
            System.out.println("Saved movies loaded.");

            final OverviewOutputData outputData =
                    new OverviewOutputData(
                            username,
                            preferences,
                            reviews,
                            toResults(movies),
                            profileDataAccess.getProfilePicturePath(username));

            presenter.prepareSuccessView(outputData);
        }
        catch (ProfileDataAccessException exception) {

            System.out.println("===== PROFILE LOADING ERROR =====");
            exception.printStackTrace();
            System.out.println("=================================");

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
            results.add(new MovieResult(
                    movie.getId(),
                    movie.getTitle(),
                    movie.getReleaseYear(),
                    movie.getPosterUrl(),
                    movie.getVoteAverage()));
        }

        return results;
    }
}