package use_case.search_movie;

import java.util.List;

/**
 * Defines how application outcomes cross into a presentation adapter.
 *
 * <ul>
 *   <li>Input: The search interactor supplies results, genre choices, or a failure.
 *   <li>Action: Defines how application outcomes cross into a presentation adapter.
 *   <li>Output: Swing presenters update view models, and JSON presenters capture native response
 *       data.
 * </ul>
 *
 * <p>SOLID: DIP keeps search business rules independent of presentation implementations.
 *
 * <p>Pattern: Output port in the Adapter structure.
 */
public interface SearchMovieOutputBoundary {

  /**
   * Accepts the application outcome for presentation without changing business rules.
   *
   * <ul>
   *   <li>Input: The corresponding search/details interactor supplies a successful response DTO.
   *   <li>Action: Accepts the application outcome for presentation without changing business rules.
   *   <li>Output: The implementing presenter updates a view model or captures native JSON.
   * </ul>
   *
   * <p>SOLID: DIP keeps search business rules independent of presentation implementations.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param outputData search result DTO supplied by the interactor
   */
  void prepareSuccessView(SearchMovieOutputData outputData);

  /**
   * Accepts a failure for presentation using the existing output contract.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a human-readable failure message.
   *   <li>Action: Accepts a failure for presentation using the existing output contract.
   *   <li>Output: The implementing presenter updates an error state or records a backend failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps search business rules independent of presentation implementations.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param errorMessage readable failure supplied by the presenter or interactor
   */
  void prepareFailView(String errorMessage);

  /**
   * Accepts filter choices without depending on a concrete Swing control.
   *
   * <ul>
   *   <li>Input: The search interactor supplies the sorted list of available genre names.
   *   <li>Action: Accepts filter choices without depending on a concrete Swing control.
   *   <li>Output: The implementing search presenter updates the genre choices in its view model.
   * </ul>
   *
   * <p>SOLID: DIP keeps search business rules independent of presentation implementations.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param genres genre labels from the provider or selected search controls
   */
  void prepareFilterOptionsView(List<String> genres);

  /**
   * Defaults to the existing message callback while allowing JSON adapters to retain the code.
   *
   * <ul>
   *   <li>Input: The corresponding interactor supplies a stable error code and readable message.
   *   <li>Action: Defaults to the existing message callback while allowing JSON adapters to retain
   *       the code.
   *   <li>Output: Existing presenters receive the message; overriding adapters can also classify
   *       the failure.
   * </ul>
   *
   * <p>SOLID: DIP keeps search business rules independent of presentation implementations.
   *
   * <p>Pattern: Output port in the Adapter structure.
   *
   * @param code stable application failure code
   * @param message readable application failure message
   */
  default void prepareFailure(String code, String message) {
    prepareFailView(message);
  }
}
