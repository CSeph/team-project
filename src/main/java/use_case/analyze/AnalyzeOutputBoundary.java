package use_case.analyze;

/** Presentation port for detected trigger rows and subtitle-analysis failures. */
public interface AnalyzeOutputBoundary {

  /**
   * Presents detected trigger rows and their available account response settings.
   *
   * @param outputData analysis results prepared by the use case
   */
  void prepareSuccessView(AnalyzeOutputData outputData);

  /**
   * Presents a subtitle-loading or validation failure.
   *
   * @param errorMessage failure explanation prepared by the use case
   */
  void prepareFailView(String errorMessage);
}
