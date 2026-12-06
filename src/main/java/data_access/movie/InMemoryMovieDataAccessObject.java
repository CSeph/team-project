package data_access.movie;

import entity.movie.Movie;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import use_case.search_movie.SearchMovieDataAccessInterface;

/** Searches an injected movie catalogue for offline examples and deterministic tests. */
public class InMemoryMovieDataAccessObject implements SearchMovieDataAccessInterface {

  private final List<Movie> movies;

  /** Copies the supplied catalogue for subsequent title searches and metadata lookups. */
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
