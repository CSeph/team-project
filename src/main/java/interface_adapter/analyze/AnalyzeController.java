package interface_adapter.analyze;

import entity.TriggerCategory;
import java.util.List;
import use_case.analyze.AnalyzeInputBoundary;
import use_case.analyze.AnalyzeInputData;

/** Converts subtitle-analysis UI inputs into an application request. */
public class AnalyzeController {

  private final AnalyzeInputBoundary interactor;

  /**
   * Connects UI requests to the application input boundary.
   *
   * @param interactor application input boundary to invoke
   */
  public AnalyzeController(AnalyzeInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Starts this application operation through its input boundary.
   *
   * @param filePath path to the subtitle file
   * @param selectedCategories categories to include; an empty list includes all categories
   */
  public void execute(String filePath, List<TriggerCategory> selectedCategories) {
    interactor.execute(new AnalyzeInputData(filePath, selectedCategories));
  }
}
