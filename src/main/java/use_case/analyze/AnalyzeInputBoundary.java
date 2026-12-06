package use_case.analyze;

/** Input port for analyzing subtitles using selected trigger categories. */
public interface AnalyzeInputBoundary {

  /**
   * Loads and analyzes the subtitle selection supplied by the controller.
   *
   * @param inputData subtitle path and selected trigger categories
   */
  void execute(AnalyzeInputData inputData);
}
