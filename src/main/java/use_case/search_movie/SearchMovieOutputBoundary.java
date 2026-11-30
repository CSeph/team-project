package use_case.search_movie;

import java.util.List;

/** Movie-search results, filter choices, and failures reported to a presenter. */
public interface SearchMovieOutputBoundary {

  /**
   * Presents a successful application result.
   *
   * @param outputData successful application result
   */
  void prepareSuccessView(SearchMovieOutputData outputData);

  /**
   * Presents an application failure.
   *
   * @param errorMessage failure message to display
   */
  void prepareFailView(String errorMessage);

  /**
   * Presents the available genre-filter choices.
   *
   * @param genres genre filters to apply, or null to omit this filter
   */
  void prepareFilterOptionsView(List<String> genres);

  /** Supplies a stable failure code to nonvisual consumers while preserving existing presenters. */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
