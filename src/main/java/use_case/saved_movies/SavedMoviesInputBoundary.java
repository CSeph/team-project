package use_case.saved_movies;

import entity.movie.Movie;

/** Input boundary for editing the active account's saved movie collection. */
public interface SavedMoviesInputBoundary {

  /** Reads whether the selected movie is saved without changing the collection. */
  void load(String movieId);

  /** Saves an immutable snapshot of the selected movie for the active account. */
  void save(Movie movie);

  /** Removes a movie from the active account's collection; repeated removal is harmless. */
  void remove(String movieId);
}
