package data_access.profile;

import entity.movie.Movie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Turns the signed-in user's community activity into the lines shown under "My warnings &amp;
 * reviews" on the profile page.
 *
 * <p>Each line is "movie: note", newest first. Warnings the user added and reviews the user gave
 * are merged into one list. The movie is named with the title from the user's saved movies when it
 * is there, and as "Movie #id" otherwise, so the page never has to call the movie API.
 *
 * <p>If one of the two sources fails (for example the reviews function is not installed on Supabase
 * yet), the other one is still shown.
 */
public class CommunityActivitySummaries {

  private final Supplier<MyCommunityActivitySource> source;
  private final Function<String, List<Movie>> savedMovies;

  /**
   * Creates the summaries.
   *
   * @param source gives the signed-in user's community source, or null when nobody is signed in
   * @param savedMovies gives a user's saved movies, used only to look up movie titles
   */
  public CommunityActivitySummaries(
      Supplier<MyCommunityActivitySource> source, Function<String, List<Movie>> savedMovies) {
    this.source = Objects.requireNonNull(source);
    this.savedMovies = Objects.requireNonNull(savedMovies);
  }

  /**
   * Builds the user's activity lines.
   *
   * @param username the signed-in username
   * @return "movie: note" lines, newest first; empty when nobody is signed in or nothing was done
   */
  public List<String> forUser(String username) {
    final MyCommunityActivitySource community = source.get();
    if (community == null) {
      return List.of();
    }
    final List<CommunityActivity> activity = new ArrayList<>();
    activity.addAll(load(community::findMyWarnings, "your warnings"));
    activity.addAll(load(community::findMyReviews, "your reviews"));
    activity.sort(
        Comparator.comparing(
            CommunityActivity::getWhen, Comparator.nullsLast(Comparator.<Instant>reverseOrder())));

    final Map<String, String> titles = savedTitles(username);
    final List<String> lines = new ArrayList<>();
    for (CommunityActivity item : activity) {
      lines.add(movieName(titles, item.getMovieId()) + ": " + item.getNote());
    }
    return lines;
  }

  private static List<CommunityActivity> load(
      Supplier<List<CommunityActivity>> query, String what) {
    try {
      final List<CommunityActivity> result = query.get();
      return result == null ? List.of() : result;
    } catch (RuntimeException exception) {
      System.err.println("Could not load " + what + ": " + exception.getMessage());
      return List.of();
    }
  }

  private Map<String, String> savedTitles(String username) {
    final Map<String, String> titles = new HashMap<>();
    try {
      final List<Movie> movies = savedMovies.apply(username);
      if (movies != null) {
        for (Movie movie : movies) {
          titles.put(movie.getId(), titleOf(movie));
        }
      }
    } catch (RuntimeException exception) {
      System.err.println("Could not load saved movie titles: " + exception.getMessage());
    }
    return titles;
  }

  private static String titleOf(Movie movie) {
    final String title = movie.getTitle();
    return movie.getReleaseYear() > 0 ? title + " (" + movie.getReleaseYear() + ")" : title;
  }

  /**
   * Names the movie. The profile page splits each line at its first colon, so a colon inside a
   * title (as in "Star Wars: Episode IV") is turned into a dash.
   */
  static String movieName(Map<String, String> titles, String movieId) {
    final String title = titles.get(movieId);
    if (title == null || title.isBlank()) {
      return "Movie #" + movieId;
    }
    return title.replace(":", " -");
  }
}
