package use_case.analyze;

/** Input port for requesting subtitle analysis. */
public interface AnalyzeInputBoundary {

  /**
   * Starts this application operation through its input boundary.
   *
   * @param inputData subtitle-analysis request
   */
  void execute(AnalyzeInputData inputData);
}
