package data_access.movie;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import use_case.search_movie.SearchMovieDataAccessInterface;

/** Searches an injected movie catalogue through the existing application data-access port. */
public class InMemoryMovieDataAccessObject implements SearchMovieDataAccessInterface {

  private final List<Movie> movies;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param movies movie catalogue or movie retrieval port used by this component
   */
  public InMemoryMovieDataAccessObject(List<Movie> movies) {
    this.movies = new ArrayList<>(movies);
  }

  @Override
  public List<Movie> searchByTitle(String query) {
    final String lowerQuery = query.toLowerCase(Locale.ROOT);
    final List<Movie> matches = new ArrayList<>();
    for (Movie movie : movies) {
      if (movie.getTitle().toLowerCase(Locale.ROOT).contains(lowerQuery)) {
        matches.add(movie);
      }
    }
    return matches;
  }

  @Override
  public List<String> getAvailableGenres() {
    final TreeSet<String> genres = new TreeSet<>();
    for (Movie movie : movies) {
      genres.addAll(movie.getGenres());
    }
    return Collections.unmodifiableList(new ArrayList<>(genres));
  }
}
