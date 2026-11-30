package use_case.analyze;

/** Success and failure results reported by the subtitle-analysis application. */
public interface AnalyzeOutputBoundary {

  /**
   * Presents a successful application result.
   *
   * @param outputData successful application result
   */
  void prepareSuccessView(AnalyzeOutputData outputData);

  /**
   * Presents an application failure.
   *
   * @param errorMessage failure message to display
   */
  void prepareFailView(String errorMessage);
}
