package interface_adapter.analyze;

import entity.TriggerCategory;
import java.util.List;
import use_case.analyze.AnalyzeInputBoundary;
import use_case.analyze.AnalyzeInputData;

/**
 * Translates file and category selections from the Analyze view into requests to its input
 * boundary.
 */
public class AnalyzeController {

  private final AnalyzeInputBoundary interactor;

  /**
   * Connects the Analyze view controller to the use case supplied by application composition.
   *
   * @param interactor input boundary that analyzes the submitted subtitle selection
   */
  public AnalyzeController(AnalyzeInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Packages selections from the Analyze view and forwards them to the subtitle-analysis use case.
   *
   * @param filePath subtitle path selected in the upload view
   * @param selectedCategories trigger categories selected by the view, or an empty list for profile
   *     settings
   */
  public void execute(String filePath, List<TriggerCategory> selectedCategories) {
    interactor.execute(new AnalyzeInputData(filePath, selectedCategories));
  }
}
