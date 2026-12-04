package use_case.mainpage_overview;

import java.util.List;

import entity.movie.Movie;

public interface OverviewDataAccessInterface {

    String getCurrentUsername();

    List<String> getTriggerPreferenceSummaries(String username);

    List<String> getReviews(String username);

    List<Movie> getSavedMovies(String username);

    /**
     * Returns where the user's profile picture is stored.
     *
     * <p>This is a default method so existing implementations keep compiling (OCP). A wrapper
     * (decorator) around another implementation must override it and forward the call,
     * otherwise this default hides the wrapped picture.</p>
     *
     * @param username the user whose picture is wanted
     * @return the picture's file path, or null when the user has no picture
     */
    default String getProfilePicturePath(String username) {
        return null;
    }
}
