package interface_adapter.analyze;

import entity.TriggerCategory;
import java.util.List;
import use_case.analyze.AnalyzeInputBoundary;
import use_case.analyze.AnalyzeInputData;

/** Packages subtitle, category and movie selections for the analysis input boundary. */
public class AnalyzeController {

  private final AnalyzeInputBoundary interactor;

  /** Connects subtitle controls to the analysis use case. */
  public AnalyzeController(AnalyzeInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Analyzes the selected subtitle file without an associated movie. */
  public void execute(String filePath, List<TriggerCategory> selectedCategories) {
    execute(filePath, selectedCategories, null);
  }

  /** Analyzes subtitles using the supplied categories and optional movie identity. */
  public void execute(String filePath, List<TriggerCategory> selectedCategories, String mediaId) {
    interactor.execute(new AnalyzeInputData(filePath, selectedCategories, mediaId));
  }
}
