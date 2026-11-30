package use_case.search_movie.filter;

import entity.movie.Movie;

/** Matches movies released in the selected year. */
public class ReleaseYearFilter implements MovieFilter {

  private final int year;

  /**
   * Creates this component with the supplied dependencies and initial values.
   *
   * @param year release year to match
   */
  public ReleaseYearFilter(int year) {
    if (year <= 0) {
      throw new IllegalArgumentException("Release year must be positive");
    }
    this.year = year;
  }

  @Override
  public boolean matches(Movie movie) {
    return movie.getReleaseYear() == year;
  }

  public int getYear() {
    return year;
  }
}
