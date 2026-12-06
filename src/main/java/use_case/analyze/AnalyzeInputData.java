package use_case.analyze;

import entity.TriggerCategory;
import java.util.List;
import java.util.Objects;

/** Carries the subtitle path, selected categories and optional movie identity. */
public final class AnalyzeInputData {

  private final String filePath;
  private final List<TriggerCategory> selectedCategories;
  private final String mediaId;

  /** Captures a validated subtitle path, immutable selections and optional movie context. */
  public AnalyzeInputData(
      String filePath, List<TriggerCategory> selectedCategories, String mediaId) {
    this.filePath = Objects.requireNonNull(filePath, "filePath can't be null");
    this.selectedCategories =
        List.copyOf(Objects.requireNonNull(selectedCategories, "selectedCategories can't be null"));
    this.mediaId = mediaId;
  }

  /** Captures subtitle analysis input without an associated movie. */
  public AnalyzeInputData(String filePath, List<TriggerCategory> selectedCategories) {
    this(filePath, selectedCategories, null);
  }

  public String getFilePath() {
    return filePath;
  }

  public List<TriggerCategory> getSelectedCategories() {
    return selectedCategories;
  }

  /**
   * Returns the movie identity associated with the selected subtitles.
   *
   * @return the movie the subtitles belong to, or null if none was selected
   */
  public String getMediaId() {
    return mediaId;
  }
}
