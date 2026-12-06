package use_case.analyze;

import entity.TriggerCategory;
import java.util.List;
import java.util.Objects;

/** Subtitle path and category selection supplied by the Analyze controller. */
public final class AnalyzeInputData {

  private final String filePath;
  private final List<TriggerCategory> selectedCategories;

  /**
   * Captures a subtitle path and copies the controller's selected categories.
   *
   * @param filePath subtitle file selected by the user
   * @param selectedCategories explicit selection, or an empty list to use the account selection
   */
  public AnalyzeInputData(String filePath, List<TriggerCategory> selectedCategories) {
    this.filePath = Objects.requireNonNull(filePath, "filePath can't be null");
    this.selectedCategories =
        List.copyOf(Objects.requireNonNull(selectedCategories, "selectedCategories can't be null"));
  }

  public String getFilePath() {
    return filePath;
  }

  public List<TriggerCategory> getSelectedCategories() {
    return selectedCategories;
  }
}
