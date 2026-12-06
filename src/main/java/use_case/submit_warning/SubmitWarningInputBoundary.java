package use_case.submit_warning;

/** Input boundary for submitting a trigger warning. */
public interface SubmitWarningInputBoundary {

  /**
   * Validates and submits the warning fields supplied by the community form.
   *
   * @param inputData selected movie/category, author, timing, description, and severity
   */
  void execute(SubmitWarningInputData inputData);
}
